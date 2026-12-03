package com.planner.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class Apartment {
    private final String id;
    private final String name;
    private final List<Premise> premises;

    public Apartment(String id, String name, List<Premise> premises) {
        this.id = id;
        this.name = name;
        this.premises = new ArrayList<>(premises);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public List<Premise> getPremises() { return premises; }

    public List<Room> getRooms() {
        return premises.stream().filter(Room.class::isInstance).map(Room.class::cast).toList();
    }

    public List<Corridor> getCorridors() {
        return premises.stream().filter(Corridor.class::isInstance).map(Corridor.class::cast).toList();
    }

    public double getTotalArea() {
        return premises.stream().mapToDouble(Premise::getArea).sum();
    }

    public List<Door> getAllDoors() {
        List<Door> result = new ArrayList<>();
        for (Premise p : premises) {
            for (Door d : p.getDoors()) {
                boolean duplicate = result.stream()
                        .anyMatch(existing -> existing.getMidpoint().approxEquals(d.getMidpoint(), 1e-2));
                if (!duplicate) result.add(d);
            }
        }
        return result;
    }

    public List<Door> getExitDoors() {
        List<Door> exits = new ArrayList<>();
        for (Premise p : premises) {
            for (Wall w : p.getWalls()) {
                if (!w.isExit()) continue;
                for (Door d : p.getDoors()) {
                    if (w.containsPoint(d.getMidpoint(), 1e-2)) {
                        boolean exists = exits.stream()
                                .anyMatch(e -> e.getMidpoint().approxEquals(d.getMidpoint(), 1e-2));
                        if (!exists) exits.add(d);
                    }
                }
            }
        }
        return exits;
    }

    public Optional<Premise> findPremiseAt(Point2D point) {
        for (Premise p : premises) {
            if (p.containsPointStrictly(point)) return Optional.of(p);
        }
        for (Premise p : premises) {
            if (p.containsPoint(point)) return Optional.of(p);
        }
        return Optional.empty();
    }

    public List<Door> getConnectingDoors(Premise a, Premise b) {
        List<Door> shared = new ArrayList<>();
        for (Door d : getAllDoors()) {
            Point2D mid = d.getMidpoint();
            if (a.isOnBoundary(mid, 1e-2) && b.isOnBoundary(mid, 1e-2)) {
                shared.add(d);
            }
        }
        return shared;
    }

    public Apartment scaled(double factor) {
        return new Apartment(id, name, premises.stream().map(p -> p.scaled(factor)).toList());
    }
}