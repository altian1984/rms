package com.dao.mapc.ecbs;

import com.dao.mapf.pojo.map.Point;

/**
 * @author Mireille
 * @date 2025 09
 */
public class Conflict {
    public enum Type { VERTEX, EDGE }

    private final String agent1, agent2;
    private final Point location;
    private final int time;
    private final Type type;

    public Conflict(String agent1, String agent2, Point location, int time, Type type) {
        this.agent1 = agent1;
        this.agent2 = agent2;
        this.location = location;
        this.time = time;
        this.type = type;
    }

    public String getAgent1() { return agent1; }
    public String getAgent2() { return agent2; }
    public Point getLocation() { return location; }
    public int getTime() { return time; }
    public Type getType() { return type; }

    @Override
    public String toString() {
        return String.format("Conflict[%s-%s @ %s t=%d, %s]", agent1, agent2, location, time, type);
    }
}