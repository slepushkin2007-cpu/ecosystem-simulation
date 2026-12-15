package ru.ecosystem.persistence;

import java.util.List;

public class SimulationStateDto {
    public int tick;
    public int width;
    public int height;
    public long seed;
    public List<CellDto> cells;

    public static class CellDto {
        public int x;
        public int y;
        public int grassLevel;
        public String animalType;
        public int energy;
        public int age;
    }
}