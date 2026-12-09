package ru.ecosystem.app;

import ru.ecosystem.model.GenerationResult;
import ru.ecosystem.model.Simulation;
import ru.ecosystem.model.SimulationConfig;
import ru.ecosystem.output.ConsolePrinter;

import java.util.Scanner;

public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        String mode = "sim";
        int width = 10;
        int height = 10;
        long seed = 42L;
        int ticks = 10;
        int herbivores = 10;
        int predators = 3;
        int grass = 20;

        if (args.length == 0) {
            Scanner sc = new Scanner(System.in);
            System.out.println("=== ЭКОСИСТЕМА НА РЕШЁТКЕ ===");
            System.out.println("1. Автоматическая симуляция");
            System.out.println("2. Интерактивная игра (ручное управление)");
            System.out.print("Выберите режим (1 или 2): ");
            String choice = sc.nextLine().trim();
            if (choice.equals("2")) {
                args = new String[]{"--mode", "game"};
            } else {
                args = new String[]{"--mode", "sim"};
            }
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
                default -> {
                    System.err.println("Неизвестный аргумент: " + args[i]);
                    System.exit(1);
                }
            }
        }

        int maxArea = width * height;
        if (grass > maxArea) {
            grass = Math.max(0, maxArea / 2);
        }
        if (herbivores + predators > maxArea) {
            herbivores = Math.max(0, maxArea / 4);
            predators = Math.max(0, maxArea / 4);
        }

        SimulationConfig config = SimulationConfig.builder()
                .width(width)
                .height(height)
                .seed(seed)
                .initialHerbivores(herbivores)
                .initialPredators(predators)
                .initialGrassCells(grass)
                .build();

        Simulation sim = new Simulation(config);

        if (mode.equals("game")) {
            new GameEngine(sim).start();
            return;
        }

        ConsolePrinter printer = new ConsolePrinter();
        System.out.println("=== Старт симуляции ===");
        System.out.printf("Поле: %dx%d, Сид: %d, Поколений: %d%n", width, height, seed, ticks);

        for (int i = 0; i < ticks; i++) {
            GenerationResult result = sim.step();

            result.events().forEach(printer::onEvent);

            if (result.tick() % 5 == 0 || result.finished()) {
                System.out.printf("--- Поколение %d: Трава=%d, Травоядные=%d, Хищники=%d ---%n",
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
        System.out.println("=== Конец симуляции ===");
    }
}