package ru.ecosystem.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ParallelEquivalenceTest {

    @Test
    void testParallelResultMatchesSequential() throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(20).height(20).seed(42L)
                .initialGrassCells(50).initialHerbivores(15).initialPredators(5)
                .build();

        Simulation seq = new Simulation(config);
        Simulation parBase = new Simulation(config);
        ParallelSimulation par = new ParallelSimulation(parBase, 8);
        try {
            for (int i = 0; i < 5; i++) {
                GenerationResult r1 = seq.step();
                GenerationResult r2 = par.step();
                assertEquals(r1.stats().herbivores(), r2.stats().herbivores());
                assertEquals(r1.stats().predators(), r2.stats().predators());
                assertEquals(r1.stats().grassTotalLevel(), r2.stats().grassTotalLevel());
            }
        } finally {
            par.shutdown();
        }
    }
}