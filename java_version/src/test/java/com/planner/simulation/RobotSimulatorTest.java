package com.planner.simulation;

import com.planner.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class RobotSimulatorTest {

    @Test
    void successRateIncreasesWithStepBudgetAndStaysInsideBounds() {
        Door shared = new Door(new Point2D(3, 1), new Point2D(3, 2), "Wood");
        Room r1 = new Room("r1", "Room 1", "LIVING", List.of(
                new Wall(new Point2D(0, 0), new Point2D(3, 0), false, 0, 0.2),
                new Wall(new Point2D(3, 0), new Point2D(3, 3), false, 1, 0.2),
                new Wall(new Point2D(3, 3), new Point2D(0, 3), false, 0, 0.2),
                new Wall(new Point2D(0, 3), new Point2D(0, 0), false, 0, 0.2)
        ), List.of(shared));

        Room r2 = new Room("r2", "Room 2", "BEDROOM", List.of(
                new Wall(new Point2D(3, 0), new Point2D(6, 0), false, 0, 0.2),
                new Wall(new Point2D(6, 0), new Point2D(6, 3), false, 0, 0.2),
                new Wall(new Point2D(6, 3), new Point2D(3, 3), false, 0, 0.2),
                new Wall(new Point2D(3, 3), new Point2D(3, 0), false, 1, 0.2)
        ), List.of(shared));

        Apartment apt = new Apartment("a1", "SimFlat", List.of(r1, r2));
        RobotSimulator sim = new RobotSimulator(0.5, 10, 3.0);

        Point2D start = new Point2D(1.0, 1.5);
        Point2D goal = new Point2D(5.0, 1.5);

        var trace = sim.runSingle(apt, start, goal, 100, 123L);
        assertFalse(trace.trajectory().isEmpty());
        for (Point2D pt : trace.trajectory()) {
            assertTrue(apt.findPremiseAt(pt).isPresent(), "Robot escaped apartment at " + pt);
        }

        var benchmarks = sim.benchmark(apt, start, goal, new int[]{5, 30, 100}, 60, 42L);
        assertEquals(3, benchmarks.size());
        assertTrue(benchmarks.get(2).successRate() >= benchmarks.get(0).successRate());
    }
}