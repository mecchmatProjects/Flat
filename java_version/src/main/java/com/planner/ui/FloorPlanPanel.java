package com.planner.ui;

import com.planner.model.*;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.util.List;

public class FloorPlanPanel extends JPanel {
    private Apartment apartment;
    private List<Point2D> optimalPath = List.of();
    private List<Point2D> robotPath = List.of();

    public FloorPlanPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(760, 520));
    }

    public void setApartment(Apartment apartment) {
        this.apartment = apartment;
        this.optimalPath = List.of();
        this.robotPath = List.of();
        repaint();
    }

    public void setOptimalPath(List<Point2D> optimalPath) {
        this.optimalPath = optimalPath == null ? List.of() : optimalPath;
        repaint();
    }

    public void setRobotPath(List<Point2D> robotPath) {
        this.robotPath = robotPath == null ? List.of() : robotPath;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (apartment == null || apartment.getPremises().isEmpty()) return;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY;
        for (Premise p : apartment.getPremises()) {
            for (Wall w : p.getWalls()) {
                minX = Math.min(minX, Math.min(w.getStart().x(), w.getEnd().x()));
                minY = Math.min(minY, Math.min(w.getStart().y(), w.getEnd().y()));
                maxX = Math.max(maxX, Math.max(w.getStart().x(), w.getEnd().x()));
                maxY = Math.max(maxY, Math.max(w.getStart().y(), w.getEnd().y()));
            }
        }

        int pad = 40;
        double worldW = Math.max(1e-3, maxX - minX);
        double worldH = Math.max(1e-3, maxY - minY);
        double scale = Math.min((getWidth() - 2.0 * pad) / worldW, (getHeight() - 2.0 * pad) / worldH);
        double offsetX = (getWidth() - worldW * scale) / 2.0;
        double offsetY = (getHeight() - worldH * scale) / 2.0;

        // Premise fills
        for (Premise p : apartment.getPremises()) {
            List<Point2D> verts = p.getVertices();
            if (verts.size() < 3) continue;
            Path2D poly = new Path2D.Double();
            Point2D first = toScreen(verts.get(0), minX, maxY, scale, offsetX, offsetY);
            poly.moveTo(first.x(), first.y());
            for (int i = 1; i < verts.size(); i++) {
                Point2D pt = toScreen(verts.get(i), minX, maxY, scale, offsetX, offsetY);
                poly.lineTo(pt.x(), pt.y());
            }
            poly.closePath();
            g2.setColor(p instanceof Corridor ? new Color(238, 238, 238) : new Color(248, 248, 248));
            g2.fill(poly);
        }

        // Walls
        g2.setColor(new Color(34, 34, 34));
        for (Premise p : apartment.getPremises()) {
            for (Wall w : p.getWalls()) {
                Point2D a = toScreen(w.getStart(), minX, maxY, scale, offsetX, offsetY);
                Point2D b = toScreen(w.getEnd(), minX, maxY, scale, offsetX, offsetY);
                float stroke = (float) Math.max(2.0, w.getWidth() * scale * 0.25);
                g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_SQUARE, BasicStroke.JOIN_MITER));
                g2.draw(new Line2D.Double(a.x(), a.y(), b.x(), b.y()));
            }
        }

        // Doors
        List<Door> exits = apartment.getExitDoors();
        for (Door d : apartment.getAllDoors()) {
            Point2D a = toScreen(d.getStart(), minX, maxY, scale, offsetX, offsetY);
            Point2D b = toScreen(d.getEnd(), minX, maxY, scale, offsetX, offsetY);
            boolean isExit = exits.stream().anyMatch(e -> e.getMidpoint().approxEquals(d.getMidpoint(), 1e-2));
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(5.0f));
            g2.draw(new Line2D.Double(a.x(), a.y(), b.x(), b.y()));
            g2.setColor(isExit ? new Color(46, 125, 50) : new Color(130, 130, 130));
            g2.setStroke(new BasicStroke(2.0f));
            g2.draw(new Line2D.Double(a.x(), a.y(), b.x(), b.y()));
        }

        // Robot trace
        drawPolyline(g2, robotPath, minX, maxY, scale, offsetX, offsetY,
                new Color(216, 67, 21, 180),
                new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));

        // Optimal A* path
        drawPolyline(g2, optimalPath, minX, maxY, scale, offsetX, offsetY,
                new Color(21, 101, 192), new BasicStroke(2.2f));

        // Labels
        g2.setColor(new Color(60, 60, 60));
        g2.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 11));
        for (Premise p : apartment.getPremises()) {
            Point2D c = toScreen(p.getCenter(), minX, maxY, scale, offsetX, offsetY);
            String label = String.format("%s (%.1fm2)", p.getName(), p.getArea());
            int w = g2.getFontMetrics().stringWidth(label);
            g2.drawString(label, (int) c.x() - w / 2, (int) c.y());
        }

        g2.dispose();
    }

    private void drawPolyline(
            Graphics2D g2, List<Point2D> pts, double minX, double maxY,
            double scale, double ox, double oy, Color color, Stroke stroke
    ) {
        if (pts.size() < 2) return;
        g2.setColor(color);
        g2.setStroke(stroke);
        for (int i = 0; i < pts.size() - 1; i++) {
            Point2D a = toScreen(pts.get(i), minX, maxY, scale, ox, oy);
            Point2D b = toScreen(pts.get(i + 1), minX, maxY, scale, ox, oy);
            g2.draw(new Line2D.Double(a.x(), a.y(), b.x(), b.y()));
        }
    }

    private Point2D toScreen(Point2D p, double minX, double maxY, double scale, double ox, double oy) {
        return new Point2D(ox + (p.x() - minX) * scale, oy + (maxY - p.y()) * scale);
    }
}