package com.planner.model;

public class Door {
    private final Point2D start;
    private final Point2D end;
    private final String material;

    public Door(Point2D start, Point2D end, String material) {
        this.start = start;
        this.end = end;
        this.material = material;
    }

    public Point2D getStart() { return start; }
    public Point2D getEnd() { return end; }
    public String getMaterial() { return material; }

    public Point2D getMidpoint() { return start.midpoint(end); }
    public double getLength() { return start.distanceTo(end); }

    public boolean containsPoint(Point2D p, double tol) {
        return GeometryUtils.isPointOnSegment(p, start, end, tol);
    }

    public Door scaled(double factor) {
        return new Door(
                new Point2D(start.x() * factor, start.y() * factor),
                new Point2D(end.x() * factor, end.y() * factor),
                material
        );
    }
}