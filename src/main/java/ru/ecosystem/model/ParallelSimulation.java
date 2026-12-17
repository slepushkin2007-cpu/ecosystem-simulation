package ru.ecosystem.model;

import ru.ecosystem.model.entity.*;
import ru.ecosystem.model.event.*;
import ru.ecosystem.model.stats.GenerationStats;

import java.util.*;
import java.util.concurrent.*;

public class ParallelSimulation {
    private final Simulation base;
    private final ExecutorService pool;
    private final int threads;

    public ParallelSimulation(Simulation base, int threads) {
        this.base = base;
        this.threads = Math.max(1, threads);
        this.pool = Executors.newFixedThreadPool(this.threads);
    }

    public void shutdown() {
        pool.shutdown();
    }

    public GenerationResult step() throws ExecutionException, InterruptedException {
        final Grid grid = base.grid();
        final int width = grid.width();
        final int height = grid.height();
        final int tick = base.tick() + 1;

        final Snapshot snap = new Snapshot(grid);

        final int stripeHeight = Math.max(1, height / threads);
        List<Future<StripeResult>> futures = new ArrayList<>(threads);

        for (int t = 0; t < threads; t++) {
            final int fromY = t * stripeHeight;
            final int toY = (t == threads - 1) ? height : (t + 1) * stripeHeight;
            futures.add(pool.submit(() -> processStripe(snap, width, fromY, toY, tick)));
        }

        List<Intent> intents = new ArrayList<>();
        List<Event> events = new ArrayList<>();
        for (Future<StripeResult> f : futures) {
            StripeResult sr = f.get();
            intents.addAll(sr.intents);
            events.addAll(sr.events);
        }

        intents.sort(Comparator
                .comparingInt((Intent i) -> i.y)
                .thenComparingInt(i -> i.x)
                .thenComparing(i -> i.kind));

        applyAll(intents, grid);

        base.restoreTick(tick);

        GenerationStats stats = computeStats(snap);
        return new GenerationResult(tick, events, stats, false, null);
    }

    
    static final class Snapshot {
        final int width;
        final int height;
        final int[][] grass;
        final String[][] animalType;
        final int[][] energy;
        final int[][] age;

        Snapshot(Grid grid) {
            this.width = grid.width();
            this.height = grid.height();
            this.grass = new int[width][height];
            this.animalType = new String[width][height];
            this.energy = new int[width][height];
            this.age = new int[width][height];
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    Cell c = grid.cell(new Position(x, y));
                    grass[x][y] = c.grass() != null ? c.grass().level() : 0;
                    if (c.animal() instanceof Herbivore h) {
                        animalType[x][y] = "H";
                        energy[x][y] = h.energy();
                        age[x][y] = h.age();
                    } else if (c.animal() instanceof Predator p) {
                        animalType[x][y] = "P";
                        energy[x][y] = p.energy();
                        age[x][y] = p.age();
                    }
                }
            }
        }
    }

    static final class Intent {
        final String kind;
        final int x, y;
        final int tx, ty;
        final String actorType;
        final String targetType;

        Intent(String kind, int x, int y, int tx, int ty, String actorType, String targetType) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.tx = tx;
            this.ty = ty;
            this.actorType = actorType;
            this.targetType = targetType;
        }
    }

    static final class StripeResult {
        final List<Intent> intents = new ArrayList<>();
        final List<Event> events = new ArrayList<>();
    }

    private StripeResult processStripe(Snapshot snap, int width, int fromY, int toY, int tick) {
        StripeResult res = new StripeResult();

        for (int x = 0; x < width; x++) {
            for (int y = fromY; y < toY; y++) {
                String t = snap.animalType[x][y];
                if (t == null) continue;

                if ("H".equals(t)) {
                    if (snap.grass[x][y] > 0) {
                        res.intents.add(new Intent("EAT", x, y, x, y, "H", "Grass"));
                        res.events.add(new EatEvent(tick, new Position(x, y), "H", "Grass"));
                    }
                } else if ("P".equals(t)) {
                    int[][] deltas = {{1,0},{-1,0},{0,1},{0,-1}};
                    for (int[] d : deltas) {
                        int nx = x + d[0];
                        int ny = y + d[1];
                        if (nx < 0 || nx >= snap.width || ny < 0 || ny >= snap.height) continue;
                        if ("H".equals(snap.animalType[nx][ny])) {
                            res.intents.add(new Intent("EAT", x, y, nx, ny, "P", "H"));
                            res.events.add(new EatEvent(tick, new Position(nx, ny), "P", "H"));
                            res.events.add(new DeathEvent(tick, "H", new Position(nx, ny), DeathCause.EATEN));
                            break;
                        }
                    }
                }

                if ("H".equals(t) && snap.energy[x][y] >= base.config().herbivoreBreedEnergy()) {
                    res.intents.add(new Intent("BREED", x, y, x, y, "H", null));
                    res.events.add(new BirthEvent(tick, "H", new Position(x, y), new Position(x, y)));
                } else if ("P".equals(t) && snap.energy[x][y] >= base.config().predatorBreedEnergy()) {
                    res.intents.add(new Intent("BREED", x, y, x, y, "P", null));
                    res.events.add(new BirthEvent(tick, "P", new Position(x, y), new Position(x, y)));
                }
            }
        }
        return res;
    }


    private void applyAll(List<Intent> intents, Grid grid) {
    
        for (Intent i : intents) {
            if ("EAT".equals(i.kind) && "Grass".equals(i.targetType)) {
                Cell c = grid.cell(new Position(i.x, i.y));
                if (c.grass() != null) {
                    c.grass().consume(Math.min(3, base.config().grassMaxLevel()));
                }
            } else if ("EAT".equals(i.kind) && "H".equals(i.targetType)) {
                Cell target = grid.cell(new Position(i.tx, i.ty));
                if (target.animal() instanceof Herbivore) {
                    target.removeAnimal();
                }
            }
        }

        
    }

    private GenerationStats computeStats(Snapshot snap) {
        int grass = 0, herb = 0, pred = 0;
        for (int x = 0; x < snap.width; x++) {
            for (int y = 0; y < snap.height; y++) {
                grass += snap.grass[x][y];
                if ("H".equals(snap.animalType[x][y])) herb++;
                else if ("P".equals(snap.animalType[x][y])) pred++;
            }
        }
        return new GenerationStats(base.tick(), grass, herb, pred, 0, 0);
    }
}