package com.planner.model;

import java.util.List;

public class Corridor extends Premise {
    private final double minWidth;

    public Corridor(String id, String name, double minWidth, List<Wall> walls, List<Door> doors) {
        super(id, name, walls, doors);
        this.minWidth = minWidth;
    }

    public double getMinWidth() { return minWidth; }

    @Override
    public String getType() { return "CORRIDOR"; }

    @Override
    public Corridor scaled(double factor) {
        return new Corridor(
                getId(), getName(), minWidth * factor,
                getWalls().stream().map(w -> w.scaled(factor)).toList(),
                getDoors().stream().map(d -> d.scaled(factor)).toList()
        );
    }
}