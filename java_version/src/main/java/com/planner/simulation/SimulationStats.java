package com.planner.simulation;

import com.planner.model.Point2D;
import java.util.List;

public final class SimulationStats {
    private SimulationStats() {}

    public record SimulationTrace(
            List<Point2D> trajectory,
            boolean succeeded,
            int stepsTaken,
            int premisesVisited
    ) {}

    public record StepBenchmark(
            int maxSteps,
            double successRate,
            double avgPremisesVisited
    ) {}
}