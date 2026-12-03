package com.planner.io;

import com.planner.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class StorageAndAdapterTest {

    @Test
    void roundTripsApartmentJsonAndProject1Polygons() {
        Room room = new Room("r1", "Kitchen", "KITCHEN", List.of(
                new Wall(new Point2D(0, 0), new Point2D(3, 0), false, 0, 0.2),
                new Wall(new Point2D(3, 0), new Point2D(3, 3), false, 0, 0.2),
                new Wall(new Point2D(3, 3), new Point2D(0, 3), false, 0, 0.2),
                new Wall(new Point2D(0, 3), new Point2D(0, 0), false, 0, 0.2)
        ), List.of());
        Corridor corridor = new Corridor("c1", "Hall", 1.5, List.of(
                new Wall(new Point2D(3, 0), new Point2D(5, 0), true, 1, 0.2),
                new Wall(new Point2D(5, 0), new Point2D(5, 3), false, 0, 0.2),
                new Wall(new Point2D(5, 3), new Point2D(3, 3), false, 0, 0.2),
                new Wall(new Point2D(3, 3), new Point2D(3, 0), false, 0, 0.2)
        ), List.of(new Door(new Point2D(3.5, 0), new Point2D(4.5, 0), "Steel")));

        Apartment original = new Apartment("a1", "Flat", List.of(room, corridor));
        ApartmentStorage storage = new ApartmentStorage();

        Apartment restored = storage.fromJson(storage.toJson(original));
        assertEquals(1, restored.getRooms().size());
        assertEquals(1, restored.getCorridors().size());
        assertEquals(original.getTotalArea(), restored.getTotalArea(), 1e-6);

        var dtos = Project1Adapter.exportToProject1(restored);
        assertEquals(2, dtos.size());
        assertEquals(4, dtos.get(0).corners().size());

        Apartment imported = Project1Adapter.importFromProject1("a2", "Imported", dtos);
        assertEquals(original.getTotalArea(), imported.getTotalArea(), 1e-6);
    }
}