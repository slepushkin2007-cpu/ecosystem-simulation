package ru.ecosystem.app;

import ru.ecosystem.model.*;
import ru.ecosystem.model.entity.*;
import ru.ecosystem.output.ConsolePrinter;
import ru.ecosystem.output.ConsoleRenderer;
import ru.ecosystem.persistence.SimulationPersistence;

import java.util.Scanner;

public class GameEngine {
    private Simulation sim;
    private final SimulationConfig baseConfig;
    private final ConsoleRenderer renderer = new ConsoleRenderer();
    private final ConsolePrinter printer = new ConsolePrinter();
    private final Scanner scanner = new Scanner(System.in);

    public GameEngine(Simulation sim) {
        this.sim = sim;
        this.baseConfig = sim.config();
    }

    public void start() {
        System.out.println("=== ИНТЕРАКТИВНЫЙ РЕЖИМ ===");
        printHelp();

        while (true) {
            renderer.render(sim.grid());
            System.out.printf("Поколение: %d | Введите команду (help — список): ", sim.tick());
            String input = scanner.nextLine().trim();

            if (input.isEmpty()) continue;

            if (input.equalsIgnoreCase("quit")) {
                System.out.println("Выход из игры.");
                break;
            }

            if (input.equalsIgnoreCase("help")) {
                printHelp();
                continue;
            }

            if (input.equalsIgnoreCase("clear")) {
                clearScreen();
                continue;
            }

            if (input.equalsIgnoreCase("stats")) {
                printStats(sim.stats());
                continue;
            }

            if (input.equalsIgnoreCase("step")) {
                GenerationResult res = sim.step();
                res.events().forEach(printer::onEvent);
                continue;
            }

            if (input.startsWith("save ")) {
                String path = input.substring("save ".length()).trim();
                try {
                    SimulationPersistence.save(sim, path);
                    System.out.println("Сохранено в " + path);
                } catch (Exception e) {
                    System.out.println("Ошибка сохранения: " + e.getMessage());
                }
                continue;
            }

            if (input.startsWith("load ")) {
                String path = input.substring("load ".length()).trim();
                try {
                    sim = SimulationPersistence.load(path, baseConfig);
                    System.out.println("Загружено из " + path + " (tick=" + sim.tick() + ")");
                } catch (Exception e) {
                    System.out.println("Ошибка загрузки: " + e.getMessage());
                }
                continue;
            }

            String[] parts = input.split("\\s+");
            if (parts.length == 2) {
                try {
                    int tx = Integer.parseInt(parts[0]);
                    int ty = Integer.parseInt(parts[1]);
                    movePredator(tx, ty);
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите два числа через пробел или команду help.");
                }
            } else {
                System.out.println("Неизвестная команда. Введите help для списка.");
            }
        }
    }

    private void printHelp() {
        System.out.println("Команды:");
        System.out.println("  x y             — переместить ближайшего Хищника(P) в координату (x, y)");
        System.out.println("  step            — симуляция делает один шаг");
        System.out.println("  save file.json  — сохранить состояние в JSON");
        System.out.println("  load file.json  — загрузить состояние из JSON");
        System.out.println("  stats           — показать статистику поколения");
        System.out.println("  clear           — очистить экран");
        System.out.println("  help            — эта справка");
        System.out.println("  quit            — выход");
    }

    private void printStats(ru.ecosystem.model.stats.GenerationStats s) {
        System.out.printf("Поколение %d: Трава=%d, Травоядные=%d, Хищники=%d%n",
                s.tick(), s.grassTotalLevel(), s.herbivores(), s.predators());
    }

    private void clearScreen() {
        for (int i = 0; i < 50; i++) System.out.println();
    }

    private void movePredator(int tx, int ty) {
        Position target = new Position(tx, ty);
        if (!sim.grid().inside(target)) {
            System.out.println("Вы вышли за границы поля!");
            return;
        }

        for (int x = 0; x < sim.grid().width(); x++) {
            for (int y = 0; y < sim.grid().height(); y++) {
                Position p = new Position(x, y);
                if (sim.grid().cell(p).animal() instanceof Predator pred) {
                    if (sim.grid().cell(target).isEmpty()) {
                        sim.grid().cell(p).removeAnimal();
                        pred.moveTo(target);
                        sim.grid().cell(target).setAnimal(pred);
                        System.out.println("Хищник перемещен в " + target);

                        GenerationResult res = sim.step();
                        res.events().forEach(printer::onEvent);
                        return;
                    } else {
                        System.out.println("Клетка занята!");
                        return;
                    }
                }
            }
        }
        System.out.println("На поле нет хищников!");
    }
}