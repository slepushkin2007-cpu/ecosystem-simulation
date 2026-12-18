package ru.ecosystem.app;

import ru.ecosystem.model.*;
import ru.ecosystem.output.ConsolePrinter;
import ru.ecosystem.persistence.SimulationPersistence;

import java.io.File;
import java.util.Scanner;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        String mode = "sim";
        int width = 10;
        int height = 10;
        long seed = 42L;
        int ticks = 10;
        int herbivores = 10;
        int predators = 3;
        int grass = 20;
        String savePath = null;
        String loadPath = null;
        int threads = 1;

        if (args.length == 0) {
            Scanner sc = new Scanner(System.in);
            System.out.println("=== ЭКОСИСТЕМА НА РЕШЁТКЕ ===");
            System.out.println("1. Автоматическая симуляция");
            System.out.println("2. Интерактивная игра (ручное управление)");
            System.out.print("Выберите режим (1 или 2): ");
            String choice = sc.nextLine().trim();
            args = choice.equals("2")
                    ? new String[]{"--mode", "game"}
                    : new String[]{"--mode", "sim"};
        }

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--mode" -> mode = args[++i];
                case "--width" -> width = Integer.parseInt(args[++i]);
                case "--height" -> height = Integer.parseInt(args[++i]);
                case "--seed" -> seed = Long.parseLong(args[++i]);
                case "--ticks" -> ticks = Integer.parseInt(args[++i]);
                case "--herbivores" -> herbivores = Integer.parseInt(args[++i]);
                case "--predators" -> predators = Integer.parseInt(args[++i]);
                case "--grass" -> grass = Integer.parseInt(args[++i]);
                case "--save" -> savePath = args[++i];
                case "--load" -> loadPath = args[++i];
                case "--threads" -> threads = Integer.parseInt(args[++i]);
                default -> {
                    System.err.println("Неизвестный аргумент: " + args[i]);
                    System.exit(1);
                }
            }
        }

        int maxArea = width * height;
        if (grass > maxArea) grass = Math.max(0, maxArea / 2);
        if (herbivores + predators > maxArea) {
            herbivores = Math.max(0, maxArea / 4);
            predators = Math.max(0, maxArea / 4);
        }

        SimulationConfig config = SimulationConfig.builder()
                .width(width).height(height).seed(seed)
                .initialHerbivores(herbivores)
                .initialPredators(predators)
                .initialGrassCells(grass)
                .build();

        Simulation sim;
        if (loadPath != null) {
            sim = SimulationPersistence.load(loadPath, config);
            System.out.println("Загружено из " + loadPath + " (tick=" + sim.tick() + ")");
        } else {
            sim = new Simulation(config);
        }

        if (mode.equals("game")) {
            new GameEngine(sim).start();
            return;
        }

        ParallelSimulation par = threads > 1 ? new ParallelSimulation(sim, threads) : null;
        ConsolePrinter printer = new ConsolePrinter();

        System.out.println("=== Старт симуляции ===");
        System.out.printf("Поле: %dx%d, Сид: %d, Поколений: %d, Потоков: %d%n",
                width, height, seed, ticks, threads);

        try {
            for (int i = 0; i < ticks; i++) {
                GenerationResult result = (par != null) ? par.step() : sim.step();
                result.events().forEach(printer::onEvent);

                if (result.tick() % 5 == 0 || result.finished()) {
                    System.out.printf("--- Поколение %d: Трава=%d, H=%d, P=%d ---%n",
                            result.tick(),
                            result.stats().grassTotalLevel(),
                            result.stats().herbivores(),
                            result.stats().predators());
                }
                if (result.finished()) {
                    System.out.println("Симуляция завершена: " + result.finishReason());
                    break;
                }
            }
        } finally {
            if (par != null) par.shutdown();
        }

        if (savePath != null) {
            SimulationPersistence.save(sim, savePath);
            System.out.println("Состояние сохранено в " + savePath);
        }
        System.out.println("=== Конец симуляции ===");
    }
}