package com.planner.io;

import java.util.HashMap;
import java.util.Map;

public class LayoutRequirements {
    private double minTotalArea = 25.0;
    private double maxTotalArea = 200.0;
    private double minRoomArea = 8.0;
    private double minCorridorWidth = 1.0;
    private int minExitDoors = 1;
    private boolean requireAllPremisesConnected = true;
    private Map<String, Double> minAreaByCategory = new HashMap<>();

    public double getMinTotalArea() { return minTotalArea; }
    public void setMinTotalArea(double minTotalArea) { this.minTotalArea = minTotalArea; }
    public double getMaxTotalArea() { return maxTotalArea; }
    public void setMaxTotalArea(double maxTotalArea) { this.maxTotalArea = maxTotalArea; }
    public double getMinRoomArea() { return minRoomArea; }
    public void setMinRoomArea(double minRoomArea) { this.minRoomArea = minRoomArea; }
    public double getMinCorridorWidth() { return minCorridorWidth; }
    public void setMinCorridorWidth(double minCorridorWidth) { this.minCorridorWidth = minCorridorWidth; }
    public int getMinExitDoors() { return minExitDoors; }
    public void setMinExitDoors(int minExitDoors) { this.minExitDoors = minExitDoors; }
    public boolean isRequireAllPremisesConnected() { return requireAllPremisesConnected; }
    public void setRequireAllPremisesConnected(boolean v) { this.requireAllPremisesConnected = v; }
    public Map<String, Double> getMinAreaByCategory() { return minAreaByCategory; }
    public void setMinAreaByCategory(Map<String, Double> map) { this.minAreaByCategory = map; }
}