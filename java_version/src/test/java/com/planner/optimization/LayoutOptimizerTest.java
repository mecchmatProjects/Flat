package com.planner.optimization;

import com.planner.io.LayoutRequirements;
import com.planner.model.*;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class LayoutOptimizerTest {

    @Test
    void fixesSmallAreaDisconnectedRoomsAndMissingExit() {
        Room r1 = new Room("r1", "Small Room", "BEDROOM", List.of(
                new Wall(new Point2D(0, 0), new Point2D(2, 0), false, 0, 0.2),
                new Wall(new Point2D(2, 0), new Point2D(2, 2), false, 0, 0.2),
                new Wall(new Point2D(2, 2), new Point2D(0, 2), false, 0, 0.2),
                new Wall(new Point2D(0, 2), new Point2D(0, 0), false, 0, 0.2)
        ), List.of());

        Corridor c1 = new Corridor("c1", "Hall", 1.0, List.of(
                new Wall(new Point2D(2, 0), new Point2D(3, 0), false, 0, 0.2),
                new Wall(new Point2D(3, 0), new Point2D(3, 2), false, 0, 0.2),
                new Wall(new Point2D(3, 2), new Point2D(2, 2), false, 0, 0.2),
                new Wall(new Point2D(2, 2), new Point2D(2, 0), false, 0, 0.2)
        ), List.of());

        Apartment apt = new Apartment("a1", "Broken", List.of(r1, c1));
        LayoutRequirements req = new LayoutRequirements();
        req.setMinTotalArea(20.0);
        req.setMinRoomArea(10.0);
        req.setMinCorridorWidth(1.2);
        req.setMinExitDoors(1);
        req.setRequireAllPremisesConnected(true);

        LayoutOptimizer optimizer = new LayoutOptimizer();
        var result = optimizer.optimize(apt, req);

        assertFalse(result.before().valid());
        assertTrue(result.after().valid(), () -> "Remaining violations: " + result.after().violations());
        assertTrue(optimizer.isFullyConnected(result.optimizedApartment()));
        assertTrue(result.optimizedApartment().getExitDoors().size() >= 1);
    }
}