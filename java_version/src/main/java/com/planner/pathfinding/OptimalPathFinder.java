package com.planner.pathfinding;

import com.planner.model.*;

import java.util.*;

public class OptimalPathFinder {

    private record Node(int id, Point2D pos, Set<String> premiseIds) {}
    private record Edge(int to, double weight) {}

    public PathResult findPath(Apartment apt, Point2D start, Point2D goal) {
        Optional<Premise> startPremise = apt.findPremiseAt(start);
        Optional<Premise> goalPremise = apt.findPremiseAt(goal);
        if (startPremise.isEmpty() || goalPremise.isEmpty()) {
            return PathResult.unreachable();
        }

        List<Node> nodes = new ArrayList<>();
        Node startNode = new Node(0, start, premisesContaining(apt, start));
        Node goalNode = new Node(1, goal, premisesContaining(apt, goal));
        nodes.add(startNode);
        nodes.add(goalNode);

        // Add each unique door midpoint and premise center as graph nodes
        for (Door d : apt.getAllDoors()) {
            Point2D mid = d.getMidpoint();
            nodes.add(new Node(nodes.size(), mid, premisesTouching(apt, mid)));
        }
        for (Premise p : apt.getPremises()) {
            nodes.add(new Node(nodes.size(), p.getCenter(), Set.of(p.getId())));
        }

        Map<Integer, List<Edge>> adj = new HashMap<>();
        for (int i = 0; i < nodes.size(); i++) adj.put(i, new ArrayList<>());

        // Connect pairs of nodes that share a premise and have clear interior line-of-sight
        for (int i = 0; i < nodes.size(); i++) {
            for (int j = i + 1; j < nodes.size(); j++) {
                Node a = nodes.get(i);
                Node b = nodes.get(j);
                for (String pid : a.premiseIds()) {
                    if (b.premiseIds().contains(pid)) {
                        Premise p = getPremiseById(apt, pid);
                        if (p != null && hasInteriorLineOfSight(p, a.pos(), b.pos())) {
                            double dist = a.pos().distanceTo(b.pos());
                            adj.get(i).add(new Edge(j, dist));
                            adj.get(j).add(new Edge(i, dist));
                            break;
                        }
                    }
                }
            }
        }

        return runAStar(apt, nodes, adj, 0, 1);
    }

    public PathResult findPathToNearestExit(Apartment apt, Point2D start) {
        PathResult best = PathResult.unreachable();
        for (Door exit : apt.getExitDoors()) {
            PathResult candidate = findPath(apt, start, exit.getMidpoint());
            if (candidate.reachable() && candidate.totalDistance() < best.totalDistance()) {
                best = candidate;
            }
        }
        return best;
    }

    private PathResult runAStar(Apartment apt, List<Node> nodes, Map<Integer, List<Edge>> adj, int startId, int goalId) {
        int n = nodes.size();
        double[] gScore = new double[n];
        int[] prev = new int[n];
        Arrays.fill(gScore, Double.POSITIVE_INFINITY);
        Arrays.fill(prev, -1);
        gScore[startId] = 0.0;

        Point2D goalPos = nodes.get(goalId).pos();
        PriorityQueue<Integer> open = new PriorityQueue<>(
                Comparator.comparingDouble(id -> gScore[id] + nodes.get(id).pos().distanceTo(goalPos)));
        boolean[] closed = new boolean[n];
        open.add(startId);

        while (!open.isEmpty()) {
            int cur = open.poll();
            if (cur == goalId) {
                return reconstruct(apt, nodes, prev, goalId, gScore[goalId]);
            }
            if (closed[cur]) continue;
            closed[cur] = true;

            for (Edge e : adj.get(cur)) {
                double tentative = gScore[cur] + e.weight();
                if (tentative < gScore[e.to()]) {
                    gScore[e.to()] = tentative;
                    prev[e.to()] = cur;
                    open.add(e.to());
                }
            }
        }
        return PathResult.unreachable();
    }

    private PathResult reconstruct(Apartment apt, List<Node> nodes, int[] prev, int goalId, double dist) {
        List<Point2D> points = new ArrayList<>();
        List<String> premiseOrder = new ArrayList<>();
        for (int cur = goalId; cur != -1; cur = prev[cur]) {
            points.add(nodes.get(cur).pos());
        }
        Collections.reverse(points);

        for (Point2D p : points) {
            apt.findPremiseAt(p).ifPresent(pr -> {
                if (premiseOrder.isEmpty() || !premiseOrder.get(premiseOrder.size() - 1).equals(pr.getId())) {
                    premiseOrder.add(pr.getId());
                }
            });
        }
        return new PathResult(points, premiseOrder, dist, true);
    }

    private boolean hasInteriorLineOfSight(Premise p, Point2D a, Point2D b) {
        Point2D mid = a.midpoint(b);
        if (!p.containsPoint(mid)) return false;

        for (Wall w : p.getWalls()) {
            Optional<Point2D> hit = GeometryUtils.segmentIntersection(a, b, w.getStart(), w.getEnd());
            if (hit.isPresent()) {
                Point2D pt = hit.get();
                if (!pt.approxEquals(a, 1e-2) && !pt.approxEquals(b, 1e-2)) {
                    return false;
                }
            }
        }
        return true;
    }

    private Set<String> premisesContaining(Apartment apt, Point2D pt) {
        Set<String> set = new HashSet<>();
        for (Premise p : apt.getPremises()) {
            if (p.containsPoint(pt)) set.add(p.getId());
        }
        return set;
    }

    private Set<String> premisesTouching(Apartment apt, Point2D pt) {
        Set<String> set = new HashSet<>();
        for (Premise p : apt.getPremises()) {
            if (p.isOnBoundary(pt, 1e-2) || p.containsPoint(pt)) set.add(p.getId());
        }
        return set;
    }

    private Premise getPremiseById(Apartment apt, String id) {
        for (Premise p : apt.getPremises()) {
            if (p.getId().equals(id)) return p;
        }
        return null;
    }
}