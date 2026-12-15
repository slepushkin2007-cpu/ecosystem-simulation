package ru.ecosystem.persistence;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import ru.ecosystem.model.*;
import ru.ecosystem.model.entity.*;

import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;


public class SimulationPersistence {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();


    public static void save(Simulation sim, String path) throws IOException {
        SimulationStateDto dto = new SimulationStateDto();
        dto.tick = sim.tick();
        dto.width = sim.grid().width();
        dto.height = sim.grid().height();
        dto.seed = sim.config().seed();
        dto.cells = new ArrayList<>();

        Grid grid = sim.grid();
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                Cell c = grid.cell(new Position(x, y));
                SimulationStateDto.CellDto cd = new SimulationStateDto.CellDto();
                cd.x = x;
                cd.y = y;
                cd.grassLevel = c.grass() != null ? c.grass().level() : 0;
                if (c.animal() instanceof Herbivore h) {
                    cd.animalType = "H";
                    cd.energy = h.energy();
                    cd.age = h.age();
                } else if (c.animal() instanceof Predator p) {
                    cd.animalType = "P";
                    cd.energy = p.energy();
                    cd.age = p.age();
                }
                dto.cells.add(cd);
            }
        }

        try (FileWriter writer = new FileWriter(path)) {
            GSON.toJson(dto, writer);
        }
    }


    public static Simulation load(String path, SimulationConfig baseConfig) throws IOException {
        SimulationStateDto dto;
        try (FileReader reader = new FileReader(path)) {
            dto = GSON.fromJson(reader, SimulationStateDto.class);
        }

        SimulationConfig config = SimulationConfig.builder()
                .width(dto.width)
                .height(dto.height)
                .seed(dto.seed)
                .initialGrassCells(0)
                .initialHerbivores(0)
                .initialPredators(0)
                .grassMaxLevel(baseConfig.grassMaxLevel())
                .grassGrowthPerTick(baseConfig.grassGrowthPerTick())
                .herbivoreStartEnergy(baseConfig.herbivoreStartEnergy())
                .herbivoreMetabolism(baseConfig.herbivoreMetabolism())
                .herbivoreBreedEnergy(baseConfig.herbivoreBreedEnergy())
                .herbivoreMaxAge(baseConfig.herbivoreMaxAge())
                .predatorStartEnergy(baseConfig.predatorStartEnergy())
                .predatorMetabolism(baseConfig.predatorMetabolism())
                .predatorBreedEnergy(baseConfig.predatorBreedEnergy())
                .predatorMaxAge(baseConfig.predatorMaxAge())
                .predatorGainFromPrey(baseConfig.predatorGainFromPrey())
                .build();

        Simulation sim = new Simulation(config);
        Grid grid = sim.grid();
        for (int x = 0; x < grid.width(); x++) {
            for (int y = 0; y < grid.height(); y++) {
                Cell c = grid.cell(new Position(x, y));
                if (c.grass() != null) c.setGrass(null);
                if (c.animal() != null) c.removeAnimal();
            }
        }

        for (SimulationStateDto.CellDto cd : dto.cells) {
            Position p = new Position(cd.x, cd.y);
            Cell c = grid.cell(p);
            if (cd.grassLevel > 0) {
                c.setGrass(new Grass(p, cd.grassLevel));
            }
            if ("H".equals(cd.animalType)) {
                c.setAnimal(new Herbivore(p, cd.energy, cd.age));
            } else if ("P".equals(cd.animalType)) {
                c.setAnimal(new Predator(p, cd.energy, cd.age));
            }
        }

        sim.restoreTick(dto.tick);
        return sim;
    }
}