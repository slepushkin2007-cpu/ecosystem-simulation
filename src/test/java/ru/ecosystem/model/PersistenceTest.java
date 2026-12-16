package ru.ecosystem.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.ecosystem.persistence.SimulationPersistence;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PersistenceTest {

    @Test
    void testSaveAndLoadRestoresSameState(@TempDir Path tmp) throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(10).height(10).seed(99L)
                .initialGrassCells(20).initialHerbivores(5).initialPredators(3)
                .build();
        Simulation sim = new Simulation(config);
        sim.step();
        sim.step();

        Path file = tmp.resolve("state.json");
        SimulationPersistence.save(sim, file.toString());

        Simulation loaded = SimulationPersistence.load(file.toString(), config);
        SimulationSnapshot a = sim.snapshot();
        SimulationSnapshot b = loaded.snapshot();

        assertEquals(a.cells().size(), b.cells().size());
        for (int i = 0; i < a.cells().size(); i++) {
            assertEquals(a.cells().get(i), b.cells().get(i));
        }
    }

    @Test
    void testContinueRunAfterLoad(@TempDir Path tmp) throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(8).height(8).seed(7L)
                .initialGrassCells(10).initialHerbivores(3).initialPredators(2)
                .build();
        Simulation sim = new Simulation(config);
        sim.step();

        Path file = tmp.resolve("state.json");
        SimulationPersistence.save(sim, file.toString());
        Simulation loaded = SimulationPersistence.load(file.toString(), config);
        loaded.step();

        assertTrue(loaded.tick() >= 2);
    }
}