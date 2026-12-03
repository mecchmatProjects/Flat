package com.planner.ui;

import com.planner.io.ApartmentStorage;
import com.planner.io.LayoutRequirements;
import com.planner.model.Apartment;
import com.planner.model.Point2D;
import com.planner.model.Premise;
import com.planner.optimization.LayoutOptimizer;
import com.planner.pathfinding.OptimalPathFinder;
import com.planner.pathfinding.PathResult;
import com.planner.simulation.RobotSimulator;
import com.planner.simulation.SimulationStats.SimulationTrace;
import com.planner.simulation.SimulationStats.StepBenchmark;

import javax.swing.*;
import java.awt.*;
import java.nio.file.Path;
import java.util.List;

public class MainWindow extends JFrame {
    private final ApartmentStorage storage = new ApartmentStorage();
    private final LayoutOptimizer optimizer = new LayoutOptimizer();
    private final OptimalPathFinder pathFinder = new OptimalPathFinder();
    private final RobotSimulator simulator = new RobotSimulator();

    private final FloorPlanPanel canvas = new FloorPlanPanel();
    private final JTextArea logArea = new JTextArea(7, 60);

    private Apartment apartment;
    private LayoutRequirements requirements;

    public MainWindow(Apartment initialApartment, LayoutRequirements initialRequirements) {
        super("Apartment Planner");
        this.apartment = initialApartment;
        this.requirements = initialRequirements;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(8, 8));

        add(buildToolbar(), BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);

        logArea.setEditable(false);
        logArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        logArea.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        add(new JScrollPane(logArea), BorderLayout.SOUTH);

        canvas.setApartment(apartment);
        log("Loaded: " + apartment.getName() + String.format(" (%.1f m2)", apartment.getTotalArea()));

        pack();
        setLocationRelativeTo(null);
    }

    private JPanel buildToolbar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bar.setBackground(new Color(245, 245, 245));

        JButton loadApt = new JButton("Load Layout");
        JButton loadReq = new JButton("Load Reqs");
        JButton optimizeBtn = new JButton("Optimize");
        JButton pathBtn = new JButton("Optimal Path");
        JButton robotBtn = new JButton("Robot Walk");
        JButton benchBtn = new JButton("Benchmark");

        loadApt.addActionListener(e -> onLoadApartment());
        loadReq.addActionListener(e -> onLoadRequirements());
        optimizeBtn.addActionListener(e -> onOptimize());
        pathBtn.addActionListener(e -> onFindPath());
        robotBtn.addActionListener(e -> onRobotWalk());
        benchBtn.addActionListener(e -> onBenchmark());

        for (JButton b : List.of(loadApt, loadReq, optimizeBtn, pathBtn, robotBtn, benchBtn)) {
            b.setFocusPainted(false);
            bar.add(b);
        }
        return bar;
    }

    private void onLoadApartment() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                apartment = storage.loadApartment(Path.of(chooser.getSelectedFile().getAbsolutePath()));
                canvas.setApartment(apartment);
                log("Loaded layout: " + apartment.getName());
            } catch (Exception ex) {
                log("Error loading layout: " + ex.getMessage());
            }
        }
    }

    private void onLoadRequirements() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                requirements = storage.loadRequirements(Path.of(chooser.getSelectedFile().getAbsolutePath()));
                log("Loaded requirements file.");
            } catch (Exception ex) {
                log("Error loading requirements: " + ex.getMessage());
            }
        }
    }

    private void onOptimize() {
        var res = optimizer.optimize(apartment, requirements);
        apartment = res.optimizedApartment();
        canvas.setApartment(apartment);
        log("Optimize -> Valid before: " + res.before().valid() + ", Valid after: " + res.after().valid());
        res.actions().forEach(a -> log("  + " + a));
        res.after().violations().forEach(v -> log("  ! " + v));
    }

    private void onFindPath() {
        Point2D[] endpoints = defaultEndpoints();
        PathResult res = pathFinder.findPath(apartment, endpoints[0], endpoints[1]);
        canvas.setOptimalPath(res.waypoints());
        if (res.reachable()) {
            log(String.format("Optimal path: %.2fm via %s", res.totalDistance(), res.premiseIds()));
        } else {
            log("Optimal path: unreachable");
        }
    }

    private void onRobotWalk() {
        Point2D[] endpoints = defaultEndpoints();
        SimulationTrace trace = simulator.runSingle(apartment, endpoints[0], endpoints[1], 120, System.nanoTime());
        canvas.setRobotPath(trace.trajectory());
        log(String.format("Robot walk: succeeded=%s, steps=%d, premises=%d",
                trace.succeeded(), trace.stepsTaken(), trace.premisesVisited()));
    }

    private void onBenchmark() {
        Point2D[] endpoints = defaultEndpoints();
        int[] steps = {20, 40, 60, 100, 150, 200};
        List<StepBenchmark> stats = simulator.benchmark(apartment, endpoints[0], endpoints[1], steps, 100, 42L);
        log("Steps | Success Rate | Avg Premises");
        for (StepBenchmark s : stats) {
            log(String.format("%5d | %11.1f%% | %12.2f", s.maxSteps(), s.successRate() * 100.0, s.avgPremisesVisited()));
        }
    }

    private Point2D[] defaultEndpoints() {
        List<Premise> p = apartment.getPremises();
        Point2D start = p.get(0).getCenter();
        Point2D goal = p.get(p.size() - 1).getCenter();
        return new Point2D[]{start, goal};
    }

    private void log(String line) {
        logArea.append(line + "\n");
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }
}