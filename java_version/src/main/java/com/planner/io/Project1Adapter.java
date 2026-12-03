package com.planner.io;

import com.planner.model.*;

import java.util.ArrayList;
import java.util.List;

// Bridges Apartment rooms with Project 1's polygon-corner room format
public final class Project1Adapter {

    public record RoomPolygonDto(String name, String category, List<Point2D> corners) {}

    private Project1Adapter() {}

    public static List<RoomPolygonDto> exportToProject1(Apartment apartment) {
        List<RoomPolygonDto> result = new ArrayList<>();
        for (Premise p : apartment.getPremises()) {
            String cat = (p instanceof Room r) ? r.getCategory() : "CORRIDOR";
            result.add(new RoomPolygonDto(p.getName(), cat, p.getVertices()));
        }
        return result;
    }

    public static Apartment importFromProject1(String id, String name, List<RoomPolygonDto> polygons) {
        List<Premise> premises = new ArrayList<>();
        int index = 1;
        for (RoomPolygonDto dto : polygons) {
            List<Point2D> c = dto.corners();
            List<Wall> walls = new ArrayList<>();
            for (int i = 0; i < c.size(); i++) {
                Point2D a = c.get(i);
                Point2D b = c.get((i + 1) % c.size());
                walls.add(new Wall(a, b, false, 0, 0.2));
            }
            if ("CORRIDOR".equalsIgnoreCase(dto.category())) {
                premises.add(new Corridor("cor-" + index++, dto.name(), 1.2, walls, List.of()));
            } else {
                premises.add(new Room("room-" + index++, dto.name(), dto.category(), walls, List.of()));
            }
        }
        return new Apartment(id, name, premises);
    }
}