package com.planner.model;

public class Wall {
    private final Point2D start;
    private final Point2D end;
    private boolean exit;
    private int doorCount;
    private final double width;

    public Wall(Point2D start, Point2D end, boolean exit, int doorCount, double width) {
        this.start = start;
        this.end = end;
        this.exit = exit;
        this.doorCount = Math.max(0, doorCount);
        this.width = width;
    }

    public Point2D getStart() { return start; }
    public Point2D getEnd() { return end; }
    public boolean isExit() { return exit; }
    public void setExit(boolean exit) { this.exit = exit; }
    public int getDoorCount() { return doorCount; }
    public void setDoorCount(int doorCount) { this.doorCount = Math.max(0, doorCount); }
    public double getWidth() { return width; }

    public double getLength() { return start.distanceTo(end); }
    public Point2D getMidpoint() { return start.midpoint(end); }

    public boolean containsPoint(Point2D p, double tol) {
        return GeometryUtils.isPointOnSegment(p, start, end, tol);
    }

    public Wall scaled(double factor) {
        return new Wall(
                new Point2D(start.x() * factor, start.y() * factor),
                new Point2D(end.x() * factor, end.y() * factor),
                exit, doorCount, width
        );
    }
}