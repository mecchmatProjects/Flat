package com.planner.model;

import java.util.ArrayList;
import java.util.List;

public abstract class Premise {
    private final String id;
    private final String name;
    private final List<Wall> walls;
    private final List<Door> doors;

    protected Premise(String id, String name, List<Wall> walls, List<Door> doors) {
        this.id = id;
        this.name = name;
        this.walls = new ArrayList<>(walls);
        this.doors = new ArrayList<>(doors);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<Wall> getWalls() { return walls; }
    public List<Door> getDoors() { return doors; }

    public abstract String getType();
    public abstract Premise scaled(double factor);

    // Chains wall endpoints into an ordered polygon vertex sequence
    public List<Point2D> getVertices() {
        List<Point2D> vertices = new ArrayList<>();
        if (walls.isEmpty()) return vertices;

        boolean[] used = new boolean[walls.size()];
        Point2D current = walls.get(0).getStart();
        vertices.add(current);
        Point2D next = walls.get(0).getEnd();
        used[0] = true;

        for (int step = 1; step < walls.size(); step++) {
            vertices.add(next);
            boolean found = false;
            for (int i = 0; i < walls.size(); i++) {
                if (used[i]) continue;
                Wall w = walls.get(i);
                if (w.getStart().approxEquals(next, 1e-3)) {
                    next = w.getEnd();
                    used[i] = true;
                    found = true;
                    break;
                } else if (w.getEnd().approxEquals(next, 1e-3)) {
                    next = w.getStart();
                    used[i] = true;
                    found = true;
                    break;
                }
            }
            if (!found) break;
        }
        return vertices;
    }

    // Shoelace formula for arbitrary simple polygons
    public double getArea() {
        List<Point2D> v = getVertices();
        if (v.size() < 3) return 0.0;
        double sum = 0.0;
        for (int i = 0; i < v.size(); i++) {
            Point2D a = v.get(i);
            Point2D b = v.get((i + 1) % v.size());
            sum += (a.x() * b.y()) - (b.x() * a.y());
        }
        return Math.abs(sum) * 0.5;
    }

    public Point2D getCenter() {
        List<Point2D> v = getVertices();
        if (v.isEmpty()) return new Point2D(0, 0);
        double sx = 0, sy = 0;
        for (Point2D p : v) {
            sx += p.x();
            sy += p.y();
        }
        return new Point2D(sx / v.size(), sy / v.size());
    }

    public boolean isOnBoundary(Point2D p, double tol) {
        for (Wall w : walls) {
            if (w.containsPoint(p, tol)) return true;
        }
        return false;
    }

    // Ray-casting test; strictly interior points return true
    public boolean containsPointStrictly(Point2D p) {
        if (isOnBoundary(p, 1e-4)) return false;
        List<Point2D> v = getVertices();
        if (v.size() < 3) return false;

        boolean inside = false;
        for (int i = 0, j = v.size() - 1; i < v.size(); j = i++) {
            double xi = v.get(i).x(), yi = v.get(i).y();
            double xj = v.get(j).x(), yj = v.get(j).y();
            boolean intersect = ((yi > p.y()) != (yj > p.y()))
                    && (p.x() < (xj - xi) * (p.y() - yi) / (yj - yi) + xi);
            if (intersect) inside = !inside;
        }
        return inside;
    }

    public boolean containsPoint(Point2D p) {
        return isOnBoundary(p, 1e-4) || containsPointStrictly(p);
    }
}