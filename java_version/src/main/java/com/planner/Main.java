package com.planner;

import com.planner.io.ApartmentStorage;
import com.planner.io.LayoutRequirements;
import com.planner.model.Apartment;
import com.planner.model.Point2D;
import com.planner.optimization.LayoutOptimizer;
import com.planner.pathfinding.OptimalPathFinder;
import com.planner.simulation.RobotSimulator;
import com.planner.ui.MainWindow;

import javax.swing.*;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

public class Main {
    public static void main(String[] args) throws Exception {
        ApartmentStorage storage = new ApartmentStorage();
        Apartment apt = storage.fromJson(readResource("/sample-apartment.json"));
        LayoutRequirements req = storage.parseRequirements(readResource("/sample-requirements.json"));

        if (args.length > 0 && "--cli".equals(args[0])) {
            runCli(apt, req);
            return;
        }

        SwingUtilities.invokeLater(() -> new MainWindow(apt, req).setVisible(true));
    }

    private static void runCli(Apartment apt, LayoutRequirements req) {
        var opt = new LayoutOptimizer().optimize(apt, req);
        Apartment current = opt.optimizedApartment();
        Point2D start = current.getPremises().get(0).getCenter();
        Point2D goal = current.getPremises().get(current.getPremises().size() - 1).getCenter();

        var path = new OptimalPathFinder().findPath(current, start, goal);
        System.out.printf("Valid: %s | Optimal path: %.2fm%n", opt.after().valid(), path.totalDistance());

        int[] steps = {20, 40, 80, 120, 200};
        var benchmarks = new RobotSimulator().benchmark(current, start, goal, steps, 100, 42L);
        System.out.println("Steps | Success Rate | Avg Premises");
        for (var b : benchmarks) {
            System.out.printf("%5d | %11.1f%% | %12.2f%n", b.maxSteps(), b.successRate() * 100.0, b.avgPremisesVisited());
        }
    }

    private static String readResource(String path) throws Exception {
        try (InputStream is = Main.class.getResourceAsStream(path)) {
            if (is == null) throw new IllegalStateException("Missing resource: " + path);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}