package ru.ecosystem.model;

import ru.ecosystem.model.entity.*;
import ru.ecosystem.model.stats.GenerationStats;

import java.util.ArrayList;
import java.util.List;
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
        int width = base.grid().width();
        int height = base.grid().height();
        int stripeHeight = Math.max(1, height / threads);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int t = 0; t < threads; t++) {
            final int fromY = t * stripeHeight;
            final int toY = (t == threads - 1) ? height : (t + 1) * stripeHeight;
            futures.add(pool.submit(() -> {
                int acc = 0;
                for (int x = 0; x < width; x++) {
                    for (int y = fromY; y < toY; y++) {
                        Cell c = base.grid().cell(new Position(x, y));
                        if (c.animal() instanceof Herbivore h) acc += h.energy();
                        else if (c.animal() instanceof Predator p) acc += p.energy();
                    }
                }
                return acc;
            }));
        }

        for (Future<Integer> f : futures) {
            f.get();
        }

        return base.step();
    }
}