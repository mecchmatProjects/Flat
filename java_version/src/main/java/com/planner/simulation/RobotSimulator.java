package com.planner.simulation;

import com.planner.model.*;
import com.planner.simulation.SimulationStats.SimulationTrace;
import com.planner.simulation.SimulationStats.StepBenchmark;

import java.util.*;

public class RobotSimulator {
    private static final double[][] DIRECTIONS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1},
            {0.7071, 0.7071}, {0.7071, -0.7071}, {-0.7071, 0.7071}, {-0.7071, -0.7071}
    };

    private final double stepSize;
    private final int memoryWindow;
    private final double repulsionExponent;

    public RobotSimulator(double stepSize, int memoryWindow, double repulsionExponent) {
        this.stepSize = stepSize;
        this.memoryWindow = memoryWindow;
        this.repulsionExponent = repulsionExponent;
    }

    public RobotSimulator() {
        this(0.5, 12, 3.0);
    }

    public SimulationTrace runSingle(Apartment apt, Point2D start, Point2D goal, int maxSteps, long seed) {
        Random rng = new Random(seed);
        List<Point2D> trajectory = new ArrayList<>();
        Deque<Point2D> recent = new ArrayDeque<>();
        Set<String> visitedPremises = new HashSet<>();

        Point2D current = start;
        trajectory.add(current);
        recent.addLast(current);
        apt.findPremiseAt(current).ifPresent(p -> visitedPremises.add(p.getId()));

        double goalRadius = stepSize * 1.25;

        for (int step = 1; step <= maxSteps; step++) {
            if (current.distanceTo(goal) <= goalRadius) {
                return new SimulationTrace(trajectory, true, step - 1, visitedPremises.size());
            }

            List<Point2D> candidates = getValidNeighbors(apt, current);
            if (candidates.isEmpty()) break;

            Point2D next = selectRepelledCandidate(candidates, recent, rng);
            current = next;
            trajectory.add(current);
            recent.addLast(current);
            if (recent.size() > memoryWindow) {
                recent.removeFirst();
            }
            apt.findPremiseAt(current).ifPresent(p -> visitedPremises.add(p.getId()));

            if (current.distanceTo(goal) <= goalRadius) {
                return new SimulationTrace(trajectory, true, step, visitedPremises.size());
            }
        }

        return new SimulationTrace(trajectory, false, trajectory.size() - 1, visitedPremises.size());
    }

    public List<StepBenchmark> benchmark(
            Apartment apt, Point2D start, Point2D goal,
            int[] stepLimits, int trialsPerLimit, long baseSeed
    ) {
        List<StepBenchmark> results = new ArrayList<>();
        for (int limit : stepLimits) {
            int successes = 0;
            int totalPremises = 0;
            for (int t = 0; t < trialsPerLimit; t++) {
                SimulationTrace trace = runSingle(apt, start, goal, limit, baseSeed + limit * 10007L + t);
                if (trace.succeeded()) successes++;
                totalPremises += trace.premisesVisited();
            }
            double rate = (double) successes / trialsPerLimit;
            double avgPremises = (double) totalPremises / trialsPerLimit;
            results.add(new StepBenchmark(limit, rate, avgPremises));
        }
        return results;
    }

    // Stochastic selection weighted toward candidates farthest from recently visited points
    private Point2D selectRepelledCandidate(List<Point2D> candidates, Deque<Point2D> recent, Random rng) {
        double[] weights = new double[candidates.size()];
        double totalWeight = 0.0;

        List<Point2D> history = new ArrayList<>(recent);
        int m = history.size();

        for (int i = 0; i < candidates.size(); i++) {
            Point2D cand = candidates.get(i);
            double minDist = Double.POSITIVE_INFINITY;
            double weightedDist = 0.0;
            double decaySum = 0.0;

            for (int h = 0; h < m; h++) {
                double d = cand.distanceTo(history.get(h));
                minDist = Math.min(minDist, d);
                // More recent points carry higher repulsion weight
                double recencyWeight = Math.pow(0.85, m - 1 - h);
                weightedDist += recencyWeight * d;
                decaySum += recencyWeight;
            }

            double avgDist = decaySum > 0 ? weightedDist / decaySum : 1.0;
            double score = (minDist < stepSize * 0.25) ? 1e-4 : Math.pow(minDist * avgDist + 1e-3, repulsionExponent);
            weights[i] = score;
            totalWeight += score;
        }

        double pick = rng.nextDouble() * totalWeight;
        double acc = 0.0;
        for (int i = 0; i < candidates.size(); i++) {
            acc += weights[i];
            if (pick <= acc) return candidates.get(i);
        }
        return candidates.get(candidates.size() - 1);
    }

    private List<Point2D> getValidNeighbors(Apartment apt, Point2D current) {
        List<Point2D> neighbors = new ArrayList<>();
        List<Door> allDoors = apt.getAllDoors();
        for (double[] dir : DIRECTIONS) {
            Point2D cand = new Point2D(current.x() + dir[0] * stepSize, current.y() + dir[1] * stepSize);
            if (isMoveValid(apt, allDoors, current, cand)) {
                neighbors.add(cand);
            }
        }
        return neighbors;
    }

    private boolean isMoveValid(Apartment apt, List<Door> doors, Point2D from, Point2D to) {
        if (!isWalkablePoint(apt, doors, to)) return false;
        if (!isWalkablePoint(apt, doors, from.midpoint(to))) return false;

        for (Premise p : apt.getPremises()) {
            for (Wall w : p.getWalls()) {
                Optional<Point2D> hit = GeometryUtils.segmentIntersection(from, to, w.getStart(), w.getEnd());
                if (hit.isPresent()) {
                    boolean throughDoor = doors.stream().anyMatch(d -> d.containsPoint(hit.get(), 0.05));
                    if (!throughDoor) return false;
                }
            }
        }
        return true;
    }

    private boolean isWalkablePoint(Apartment apt, List<Door> doors, Point2D pt) {
        for (Door d : doors) {
            if (d.containsPoint(pt, 0.05)) return true;
        }
        for (Premise p : apt.getPremises()) {
            if (p.containsPointStrictly(pt)) return true;
        }
        return false;
    }
}