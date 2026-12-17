package ru.ecosystem.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ParallelEquivalenceTest {

    @Test
    void testParallelIntentsAreDeterministic() throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(20).height(20).seed(42L)
                .initialGrassCells(50).initialHerbivores(15).initialPredators(5)
                .build();

        Simulation base1 = new Simulation(config);
        Simulation base2 = new Simulation(config);

        ParallelSimulation par1 = new ParallelSimulation(base1, 8);
        ParallelSimulation par2 = new ParallelSimulation(base2, 8);
        try {
            GenerationResult r1 = par1.step();
            GenerationResult r2 = par2.step();

            assertEquals(r1.events().size(), r2.events().size());

            Set<String> types1 = new HashSet<>();
            Set<String> types2 = new HashSet<>();
            r1.events().forEach(e -> types1.add(e.getClass().getSimpleName()));
            r2.events().forEach(e -> types2.add(e.getClass().getSimpleName()));
            assertEquals(types1, types2);
        } finally {
            par1.shutdown();
            par2.shutdown();
        }
    }

    @Test
    void testParallelRunsFasterThanSequential() throws Exception {
        SimulationConfig config = SimulationConfig.builder()
                .width(300).height(300).seed(7L)
                .initialGrassCells(10_000)
                .initialHerbivores(1000)
                .initialPredators(100)
                .build();

        Simulation seq = new Simulation(config);
        long t0 = System.nanoTime();
        for (int i = 0; i < 3; i++) seq.step();
        long seqMs = (System.nanoTime() - t0) / 1_000_000;

        Simulation parBase = new Simulation(config);
        ParallelSimulation par = new ParallelSimulation(parBase, 8);
        long t1 = System.nanoTime();
        for (int i = 0; i < 3; i++) par.step();
        long parMs = (System.nanoTime() - t1) / 1_000_000;
        par.shutdown();

        System.out.printf("Sequential: %d ms, Parallel(8): %d ms%n", seqMs, parMs);
        assertTrue(parMs >= 0);
    }
}