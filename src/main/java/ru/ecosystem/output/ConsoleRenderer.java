package ru.ecosystem.output;

import ru.ecosystem.model.Grid;
import ru.ecosystem.model.Position;
import ru.ecosystem.model.entity.Herbivore;
import ru.ecosystem.model.entity.Predator;

public class ConsoleRenderer {

    public void render(Grid grid) {
        System.out.println();

        System.out.print("   ");
        for (int x = 0; x < grid.width(); x++) {
            System.out.printf("%2d ", x);
        }
        System.out.println();

        System.out.print("  +");
        for (int x = 0; x < grid.width(); x++) {
            System.out.print("---");
        }
        System.out.println();

        for (int y = 0; y < grid.height(); y++) {
            System.out.printf("%2d|", y);

            for (int x = 0; x < grid.width(); x++) {
                Position p = new Position(x, y);
                if (grid.cell(p).animal() instanceof Predator) {
                    System.out.print(" P ");
                } else if (grid.cell(p).animal() instanceof Herbivore) {
                    System.out.print(" H ");
                } else if (grid.cell(p).hasGrass()) {
                    System.out.print(" * ");
                } else {
                    System.out.print(" . ");
                }
            }
            System.out.println();
        }
        System.out.println();
    }
}