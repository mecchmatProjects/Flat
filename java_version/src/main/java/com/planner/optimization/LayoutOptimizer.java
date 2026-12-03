package com.planner.optimization;

import com.planner.io.LayoutRequirements;
import com.planner.model.*;

import java.util.*;

public class LayoutOptimizer {

    public record OptimizationResult(
            Apartment optimizedApartment,
            ValidationResult before,
            ValidationResult after,
            List<String> actions
    ) {}

    public ValidationResult validate(Apartment apt, LayoutRequirements req) {
        List<String> violations = new ArrayList<>();

        double totalArea = apt.getTotalArea();
        if (totalArea < req.getMinTotalArea() - 1e-3) {
            violations.add(String.format("Total area %.2f < required %.2f", totalArea, req.getMinTotalArea()));
        }
        if (totalArea > req.getMaxTotalArea() + 1e-3) {
            violations.add(String.format("Total area %.2f > maximum %.2f", totalArea, req.getMaxTotalArea()));
        }

        for (Room r : apt.getRooms()) {
            double area = r.getArea();
            if (area < req.getMinRoomArea() - 1e-3) {
                violations.add(String.format("Room '%s' area %.2f < min %.2f", r.getName(), area, req.getMinRoomArea()));
            }
            Double catMin = req.getMinAreaByCategory().get(r.getCategory());
            if (catMin != null && area < catMin - 1e-3) {
                violations.add(String.format("Room '%s' (%s) area %.2f < category min %.2f",
                        r.getName(), r.getCategory(), area, catMin));
            }
        }

        for (Corridor c : apt.getCorridors()) {
            if (c.getMinWidth() < req.getMinCorridorWidth() - 1e-3) {
                violations.add(String.format("Corridor '%s' width %.2f < min %.2f",
                        c.getName(), c.getMinWidth(), req.getMinCorridorWidth()));
            }
        }

        int exitCount = apt.getExitDoors().size();
        if (exitCount < req.getMinExitDoors()) {
            violations.add(String.format("Exit doors %d < required %d", exitCount, req.getMinExitDoors()));
        }

        if (req.isRequireAllPremisesConnected() && !isFullyConnected(apt)) {
            violations.add("Not all premises are connected through doors");
        }

        return new ValidationResult(violations.isEmpty(), violations);
    }

    public OptimizationResult optimize(Apartment original, LayoutRequirements req) {
        ValidationResult before = validate(original, req);
        List<String> actions = new ArrayList<>();
        Apartment current = original.scaled(1.0); // deep copy

        // Step 1: Uniform scaling to satisfy minimum/maximum area and corridor width
        double requiredScale = computeRequiredScaleFactor(current, req);
        if (Math.abs(requiredScale - 1.0) > 1e-3) {
            current = current.scaled(requiredScale);
            actions.add(String.format("Scaled layout uniformly by %.3fx to meet area/width bounds", requiredScale));
        }

        // Step 2: Ensure all premises are connected by adding doors on shared wall overlaps
        if (req.isRequireAllPremisesConnected()) {
            connectDisconnectedComponents(current, actions);
        }

        // Step 3: Ensure minimum exit doors on exterior walls
        while (current.getExitDoors().size() < req.getMinExitDoors()) {
            if (!addExteriorExitDoor(current, actions)) {
                break;
            }
        }

        ValidationResult after = validate(current, req);
        return new OptimizationResult(current, before, after, actions);
    }

    private double computeRequiredScaleFactor(Apartment apt, LayoutRequirements req) {
        double minScale = 1.0;
        double totalArea = apt.getTotalArea();
        if (totalArea > 0 && totalArea < req.getMinTotalArea()) {
            minScale = Math.max(minScale, Math.sqrt(req.getMinTotalArea() / totalArea));
        }
        for (Room r : apt.getRooms()) {
            double area = r.getArea();
            if (area > 0 && area < req.getMinRoomArea()) {
                minScale = Math.max(minScale, Math.sqrt(req.getMinRoomArea() / area));
            }
            Double catMin = req.getMinAreaByCategory().get(r.getCategory());
            if (catMin != null && area > 0 && area < catMin) {
                minScale = Math.max(minScale, Math.sqrt(catMin / area));
            }
        }
        for (Corridor c : apt.getCorridors()) {
            if (c.getMinWidth() > 0 && c.getMinWidth() < req.getMinCorridorWidth()) {
                minScale = Math.max(minScale, req.getMinCorridorWidth() / c.getMinWidth());
            }
        }
        if (minScale > 1.0) {
            return minScale * 1.005; // tiny margin against floating-point boundary
        }
        if (totalArea > req.getMaxTotalArea()) {
            return Math.sqrt(req.getMaxTotalArea() / totalArea) * 0.995;
        }
        return 1.0;
    }

    public boolean isFullyConnected(Apartment apt) {
        List<Premise> premises = apt.getPremises();
        if (premises.size() <= 1) return true;
        Set<String> visited = bfsReachable(apt, premises.get(0));
        return visited.size() == premises.size();
    }

    private Set<String> bfsReachable(Apartment apt, Premise start) {
        Set<String> visited = new HashSet<>();
        Queue<Premise> queue = new ArrayDeque<>();
        visited.add(start.getId());
        queue.add(start);

        while (!queue.isEmpty()) {
            Premise cur = queue.poll();
            for (Premise other : apt.getPremises()) {
                if (visited.contains(other.getId())) continue;
                if (!apt.getConnectingDoors(cur, other).isEmpty()) {
                    visited.add(other.getId());
                    queue.add(other);
                }
            }
        }
        return visited;
    }

    private void connectDisconnectedComponents(Apartment apt, List<String> actions) {
        List<Premise> premises = apt.getPremises();
        if (premises.size() <= 1) return;

        for (int attempt = 0; attempt < premises.size(); attempt++) {
            Set<String> connected = bfsReachable(apt, premises.get(0));
            if (connected.size() == premises.size()) return;

            boolean added = false;
            outer:
            for (Premise a : premises) {
                if (!connected.contains(a.getId())) continue;
                for (Premise b : premises) {
                    if (connected.contains(b.getId())) continue;
                    if (tryInsertSharedDoor(a, b, actions)) {
                        added = true;
                        break outer;
                    }
                }
            }
            if (!added) break;
        }
    }

    private boolean tryInsertSharedDoor(Premise a, Premise b, List<String> actions) {
        for (Wall wa : a.getWalls()) {
            for (Wall wb : b.getWalls()) {
                Optional<Point2D[]> overlap = GeometryUtils.collinearOverlap(
                        wa.getStart(), wa.getEnd(), wb.getStart(), wb.getEnd());
                if (overlap.isEmpty()) continue;

                Point2D p1 = overlap.get()[0];
                Point2D p2 = overlap.get()[1];
                double len = p1.distanceTo(p2);
                if (len < 0.8) continue;

                double doorLen = Math.min(1.0, len * 0.6);
                Point2D mid = p1.midpoint(p2);
                double ux = (p2.x() - p1.x()) / len;
                double uy = (p2.y() - p1.y()) / len;

                Door door = new Door(
                        new Point2D(mid.x() - ux * doorLen / 2.0, mid.y() - uy * doorLen / 2.0),
                        new Point2D(mid.x() + ux * doorLen / 2.0, mid.y() + uy * doorLen / 2.0),
                        "Wood"
                );
                a.getDoors().add(door);
                b.getDoors().add(door);
                wa.setDoorCount(wa.getDoorCount() + 1);
                wb.setDoorCount(wb.getDoorCount() + 1);
                actions.add(String.format("Added connecting door between '%s' and '%s'", a.getName(), b.getName()));
                return true;
            }
        }
        return false;
    }

    private boolean addExteriorExitDoor(Apartment apt, List<String> actions) {
        for (Premise p : apt.getPremises()) {
            for (Wall w : p.getWalls()) {
                if (w.getLength() < 1.0 || isSharedWall(apt, p, w)) continue;
                Point2D mid = w.getMidpoint();
                double len = w.getLength();
                double ux = (w.getEnd().x() - w.getStart().x()) / len;
                double uy = (w.getEnd().y() - w.getStart().y()) / len;
                double half = 0.5;

                Door exitDoor = new Door(
                        new Point2D(mid.x() - ux * half, mid.y() - uy * half),
                        new Point2D(mid.x() + ux * half, mid.y() + uy * half),
                        "Steel"
                );
                w.setExit(true);
                w.setDoorCount(w.getDoorCount() + 1);
                p.getDoors().add(exitDoor);
                actions.add(String.format("Added exterior exit door on '%s'", p.getName()));
                return true;
            }
        }
        return false;
    }

    private boolean isSharedWall(Apartment apt, Premise owner, Wall wall) {
        for (Premise other : apt.getPremises()) {
            if (other == owner) continue;
            for (Wall ow : other.getWalls()) {
                if (GeometryUtils.collinearOverlap(
                        wall.getStart(), wall.getEnd(), ow.getStart(), ow.getEnd()).isPresent()) {
                    return true;
                }
            }
        }
        return false;
    }
}