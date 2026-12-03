package com.planner.model;

public record Point2D(double x, double y) {
    public static final double EPS = 1e-6;

    public double distanceTo(Point2D other) {
        return Math.hypot(this.x - other.x, this.y - other.y);
    }

    public Point2D midpoint(Point2D other) {
        return new Point2D((this.x + other.x) / 2.0, (this.y + other.y) / 2.0);
    }

    public boolean approxEquals(Point2D other, double eps) {
        return Math.abs(this.x - other.x) <= eps && Math.abs(this.y - other.y) <= eps;
    }

    public boolean approxEquals(Point2D other) {
        return approxEquals(other, EPS);
    }
}