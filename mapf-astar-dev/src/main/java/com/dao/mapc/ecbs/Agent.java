package com.dao.mapc.ecbs;

/**
 * @author Mireille
 * @date 2025 09
 */
import com.dao.mapf.pojo.map.Point;

import java.util.List;
import java.util.Objects;

public class Agent {
    private final String id;
    private Point start;
    private Point goal;
    private List<Point> path;
    boolean isEmpty;

    public Agent(String id, Point start, Point goal) {
        this.id = id;
        this.start = start;
        this.goal = goal;
    }

    public String getId() { return id; }
    public Point getStart() { return start; }
    public void setStart(Point start) { this.start = start; }
    public Point getGoal() { return goal; }
    public void setGoal(Point goal) { this.goal = goal; }
    public List<Point> getPath() { return path; }
    public void setPath(List<Point> path) { this.path = path; }
    public boolean isEmpty() { return isEmpty; }
    public void setEmpty(boolean empty) { isEmpty = empty; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Agent)) return false;
        Agent agent = (Agent) o;
        return id.equals(agent.id);
    }

    @Override
    public int hashCode() { return Objects.hash(id); }

    @Override
    public String toString() {
        return "Agent{" + "id='" + id + '\'' + ", start=" + start + ", goal=" + goal + '}';
    }
}