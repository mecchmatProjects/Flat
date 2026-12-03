package com.planner.model;

import java.util.Optional;

public final class GeometryUtils {
    private static final double EPS = 1e-6;

    private GeometryUtils() {}

    public static double pointToSegmentDistance(Point2D p, Point2D a, Point2D b) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double lenSq = dx * dx + dy * dy;
        if (lenSq < EPS * EPS) {
            return p.distanceTo(a);
        }
        double t = Math.max(0.0, Math.min(1.0, ((p.x() - a.x()) * dx + (p.y() - a.y()) * dy) / lenSq));
        Point2D proj = new Point2D(a.x() + t * dx, a.y() + t * dy);
        return p.distanceTo(proj);
    }

    public static boolean isPointOnSegment(Point2D p, Point2D a, Point2D b, double tol) {
        return pointToSegmentDistance(p, a, b) <= tol;
    }

    public static Optional<Point2D> segmentIntersection(Point2D a, Point2D b, Point2D c, Point2D d) {
        double rX = b.x() - a.x();
        double rY = b.y() - a.y();
        double sX = d.x() - c.x();
        double sY = d.y() - c.y();

        double denom = rX * sY - rY * sX;
        if (Math.abs(denom) < EPS) {
            return Optional.empty();
        }

        double qpx = c.x() - a.x();
        double qpy = c.y() - a.y();
        double t = (qpx * sY - qpy * sX) / denom;
        double u = (qpx * rY - qpy * rX) / denom;

        if (t >= -EPS && t <= 1.0 + EPS && u >= -EPS && u <= 1.0 + EPS) {
            return Optional.of(new Point2D(a.x() + t * rX, a.y() + t * rY));
        }
        return Optional.empty();
    }

    // Returns overlapping sub-segment if two segments are collinear and overlap with non-zero length
    public static Optional<Point2D[]> collinearOverlap(Point2D a, Point2D b, Point2D c, Point2D d) {
        double dx = b.x() - a.x();
        double dy = b.y() - a.y();
        double len = Math.hypot(dx, dy);
        if (len < EPS) return Optional.empty();

        double ux = dx / len;
        double uy = dy / len;

        // Check collinearity via perpendicular distance from c and d to line ab
        double perpC = Math.abs((c.x() - a.x()) * (-uy) + (c.y() - a.y()) * ux);
        double perpD = Math.abs((d.x() - a.x()) * (-uy) + (d.y() - a.y()) * ux);
        if (perpC > 1e-3 || perpD > 1e-3) return Optional.empty();

        double projC = (c.x() - a.x()) * ux + (c.y() - a.y()) * uy;
        double projD = (d.x() - a.x()) * ux + (d.y() - a.y()) * uy;

        double startT = Math.max(0.0, Math.min(projC, projD));
        double endT = Math.min(len, Math.max(projC, projD));
        if (endT - startT <= 1e-3) return Optional.empty();

        Point2D p1 = new Point2D(a.x() + startT * ux, a.y() + startT * uy);
        Point2D p2 = new Point2D(a.x() + endT * ux, a.y() + endT * uy);
        return Optional.of(new Point2D[]{p1, p2});
    }
}