package com.planner.model;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class ModelTest {

    @Test
    void computesAreaAndContainmentForPolygonRoom() {
        List<Wall> walls = List.of(
                new Wall(new Point2D(0, 0), new Point2D(4, 0), true, 1, 0.2),
                new Wall(new Point2D(4, 0), new Point2D(4, 3), false, 0, 0.2),
                new Wall(new Point2D(4, 3), new Point2D(0, 3), false, 0, 0.2),
                new Wall(new Point2D(0, 3), new Point2D(0, 0), false, 0, 0.2)
        );
        Door exit = new Door(new Point2D(1.5, 0), new Point2D(2.5, 0), "Steel");
        Room room = new Room("r1", "Studio", "LIVING", walls, List.of(exit));
        Apartment apt = new Apartment("a1", "Test", List.of(room));

        assertEquals(12.0, room.getArea(), 1e-6);
        assertTrue(room.containsPointStrictly(new Point2D(2, 1.5)));
        assertFalse(room.containsPointStrictly(new Point2D(5, 1.5)));
        assertEquals(1, apt.getExitDoors().size());
    }

    @Test
    void detectsCollinearWallOverlap() {
        var overlap = GeometryUtils.collinearOverlap(
                new Point2D(2, 0), new Point2D(2, 6),
                new Point2D(2, 2), new Point2D(2, 8)
        );
        assertTrue(overlap.isPresent());
        assertEquals(4.0, overlap.get()[0].distanceTo(overlap.get()[1]), 1e-3);
    }
}