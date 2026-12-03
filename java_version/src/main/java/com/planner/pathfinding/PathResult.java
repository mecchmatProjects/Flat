package com.planner.pathfinding;

import com.planner.model.Point2D;
import java.util.List;

public record PathResult(
        List<Point2D> waypoints,
        List<String> premiseIds,
        double totalDistance,
        boolean reachable
) {
    public static PathResult unreachable() {
        return new PathResult(List.of(), List.of(), Double.POSITIVE_INFINITY, false);
    }
}