package ru.ecosystem.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.ecosystem.persistence.SimulationPersistence;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CliPersistenceTest {

    @Test
    void testJsonFileIsWrittenAndReadable(@TempDir Path tmp) throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(6).height(6).seed(1L)
                .initialGrassCells(5).initialHerbivores(2).initialPredators(1)
                .build();
        Simulation sim = new Simulation(config);
        sim.step();

        Path file = tmp.resolve("state.json");
        SimulationPersistence.save(sim, file.toString());

        assertTrue(Files.exists(file), "Файл JSON должен существовать");
        String json = Files.readString(file);
        assertTrue(json.contains("\"tick\""), "В JSON должно быть поле tick");
        assertTrue(json.contains("\"cells\""), "В JSON должно быть поле cells");

        Simulation loaded = SimulationPersistence.load(file.toString(), config);
        assertEquals(sim.tick(), loaded.tick());
    }
}