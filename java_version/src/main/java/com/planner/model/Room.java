package com.planner.model;

import java.util.List;

public class Room extends Premise {
    private final String category;

    public Room(String id, String name, String category, List<Wall> walls, List<Door> doors) {
        super(id, name, walls, doors);
        this.category = category == null ? "GENERAL" : category;
    }

    public String getCategory() { return category; }

    @Override
    public String getType() { return "ROOM"; }

    @Override
    public Room scaled(double factor) {
        return new Room(
                getId(), getName(), category,
                getWalls().stream().map(w -> w.scaled(factor)).toList(),
                getDoors().stream().map(d -> d.scaled(factor)).toList()
        );
    }
}