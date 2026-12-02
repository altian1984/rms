package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.Point;

import java.util.*;

public class ConflictFinder {

    public static Conflict findCardinalConflict(Map<String, List<Point>> paths) {
        int maxTime = paths.values().stream().mapToInt(List::size).max().orElse(0);
        List<Conflict> cardinal = new ArrayList<>();
        List<Conflict> semi = new ArrayList<>();
        List<Conflict> non = new ArrayList<>();

        for (int t = 0; t < maxTime; t++) {
            for (String a1 : paths.keySet()) {
                Point p1 = getLocationAt(paths.get(a1), t);
                for (String a2 : paths.keySet()) {
                    if (a1.equals(a2)) continue;
                    Point p2 = getLocationAt(paths.get(a2), t);

                    if (p1.equals(p2)) {
                        Conflict c = new Conflict(a1, a2, p1, t, Conflict.Type.VERTEX);
                        classifyConflict(paths, c, cardinal, semi, non);
                    }

                    Point p1Prev = getLocationAt(paths.get(a1), t-1);
                    Point p2Prev = getLocationAt(paths.get(a2), t-1);
                    if (p1Prev != null && p2Prev != null && p1Prev.equals(p2) && p2Prev.equals(p1)) {
                        Conflict c = new Conflict(a1, a2, p1, t, Conflict.Type.EDGE);
                        classifyConflict(paths, c, cardinal, semi, non);
                    }
                }
            }
        }

        if (!cardinal.isEmpty()) return cardinal.get(0);
        if (!semi.isEmpty()) return semi.get(0);
        if (!non.isEmpty()) return non.get(0);
        return null;
    }

    private static void classifyConflict(Map<String, List<Point>> paths, Conflict conflict,
                                         List<Conflict> cardinal, List<Conflict> semi, List<Conflict> non) {
        boolean inc1 = willCostIncrease(paths, conflict.getAgent1(), conflict);
        boolean inc2 = willCostIncrease(paths, conflict.getAgent2(), conflict);

        if (inc1 && inc2) cardinal.add(conflict);
        else if (inc1 || inc2) semi.add(conflict);
        else non.add(conflict);
    }

    private static boolean willCostIncrease(Map<String, List<Point>> paths, String agent, Conflict conflict) {
        List<Point> path = paths.get(agent);
        if (path == null) return false;
        Point loc = getLocationAt(path, conflict.getTime());
        if (conflict.getType() == Conflict.Type.VERTEX) return loc.equals(conflict.getLocation());
        Point prev = getLocationAt(path, conflict.getTime()-1);
        return prev != null && prev.equals(conflict.getLocation());
    }

    private static Point getLocationAt(List<Point> path, int t) {
        if (t < 0) return null;
        if (t >= path.size()) return path.get(path.size()-1);
        return path.get(t);
    }
}