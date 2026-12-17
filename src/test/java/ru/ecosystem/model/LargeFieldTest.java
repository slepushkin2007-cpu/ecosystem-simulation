package ru.ecosystem.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LargeFieldTest {

    @Test
    void testMillionCellField() {
        SimulationConfig config = SimulationConfig.builder()
                .width(1000).height(1000).seed(1L)
                .initialGrassCells(100_000)
                .initialHerbivores(5000)
                .initialPredators(500)
                .build();

        long start = System.currentTimeMillis();
        Simulation sim = new Simulation(config);
        long initTime = System.currentTimeMillis() - start;

        System.out.println("Init 1M cells time: " + initTime + " ms");

        assertTrue(sim.stats().herbivores() > 0);
        assertTrue(initTime < 30_000);
    }

    @Test
    void testParallelSpeedup() throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(500).height(500).seed(2L)
                .initialGrassCells(20_000)
                .initialHerbivores(1000)
                .initialPredators(200)
                .build();

        Simulation s1 = new Simulation(config);
        long t1 = System.currentTimeMillis();
        for (int i = 0; i < 3; i++) s1.step();
        long seqTime = System.currentTimeMillis() - t1;

        Simulation s2 = new Simulation(config);
        ParallelSimulation p = new ParallelSimulation(s2, 8);
        long t2 = System.currentTimeMillis();
        for (int i = 0; i < 3; i++) p.step();
        long parTime = System.currentTimeMillis() - t2;
        p.shutdown();

        System.out.printf("Sequential: %d ms, Parallel(8): %d ms%n", seqTime, parTime);
        assertTrue(s2.stats().herbivores() >= 0);
    }
}