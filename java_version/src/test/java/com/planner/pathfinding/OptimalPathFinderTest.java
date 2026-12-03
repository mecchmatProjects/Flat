package com.planner.pathfinding;

import com.planner.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class OptimalPathFinderTest {

    @Test
    void routesThroughConnectingDoorAndBlocksWhenClosed() {
        Door shared = new Door(new Point2D(4, 1.5), new Point2D(4, 2.5), "Wood");
        Room left = new Room("r1", "Left", "LIVING", List.of(
                new Wall(new Point2D(0, 0), new Point2D(4, 0), false, 0, 0.2),
                new Wall(new Point2D(4, 0), new Point2D(4, 4), false, 1, 0.2),
                new Wall(new Point2D(4, 4), new Point2D(0, 4), false, 0, 0.2),
                new Wall(new Point2D(0, 4), new Point2D(0, 0), false, 0, 0.2)
        ), List.of(shared));

        Room right = new Room("r2", "Right", "BEDROOM", List.of(
                new Wall(new Point2D(4, 0), new Point2D(8, 0), false, 0, 0.2),
                new Wall(new Point2D(8, 0), new Point2D(8, 4), false, 0, 0.2),
                new Wall(new Point2D(8, 4), new Point2D(4, 4), false, 0, 0.2),
                new Wall(new Point2D(4, 4), new Point2D(4, 0), false, 1, 0.2)
        ), List.of(shared));

        Apartment connected = new Apartment("a1", "Connected", List.of(left, right));
        OptimalPathFinder finder = new OptimalPathFinder();

        PathResult res = finder.findPath(connected, new Point2D(1, 2), new Point2D(7, 2));
        assertTrue(res.reachable());
        assertEquals(6.0, res.totalDistance(), 1e-2);
        assertEquals(List.of("r1", "r2"), res.premiseIds());

        // Without connecting doors, goal must be unreachable
        Room isolatedLeft = new Room("r1", "Left", "LIVING", left.getWalls(), List.of());
        Room isolatedRight = new Room("r2", "Right", "BEDROOM", right.getWalls(), List.of());
        Apartment blocked = new Apartment("a2", "Blocked", List.of(isolatedLeft, isolatedRight));

        assertFalse(finder.findPath(blocked, new Point2D(1, 2), new Point2D(7, 2)).reachable());
    }
}