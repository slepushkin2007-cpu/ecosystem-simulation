package ru.ecosystem.app;

import ru.ecosystem.model.*;
import ru.ecosystem.model.entity.*;
import ru.ecosystem.output.ConsolePrinter;
import ru.ecosystem.output.ConsoleRenderer;

import java.util.Scanner;

public class GameEngine {
    private final Simulation sim;
    private final ConsoleRenderer renderer = new ConsoleRenderer();
    private final ConsolePrinter printer = new ConsolePrinter();
    private final Scanner scanner = new Scanner(System.in);

    public GameEngine(Simulation sim) {
        this.sim = sim;
    }

    public void start() {
        System.out.println("=== ИНТЕРАКТИВНЫЙ РЕЖИМ ===");
        System.out.println("Введите 'x y' чтобы переместить ближайшего Хищника(P) в эту точку.");
        System.out.println("Введите 'step' чтобы просто пропустить один шаг симуляции.");
        System.out.println("Введите 'quit' чтобы выйти.");

        while (true) {
            renderer.render(sim.grid());

            System.out.print("Ваш ход: ");
            String input = scanner.nextLine().trim();

            if (input.equalsIgnoreCase("quit")) break;

            if (input.equalsIgnoreCase("step")) {
                GenerationResult res = sim.step();
                res.events().forEach(printer::onEvent);
                continue;
            }

            String[] parts = input.split("\\s+");
            if (parts.length == 2) {
                try {
                    int tx = Integer.parseInt(parts[0]);
                    int ty = Integer.parseInt(parts[1]);
                    movePredator(tx, ty);
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: введите два числа через пробел.");
                }
            } else {
                System.out.println("Неверный формат. Введите 'x y' или 'step'.");
            }
        }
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