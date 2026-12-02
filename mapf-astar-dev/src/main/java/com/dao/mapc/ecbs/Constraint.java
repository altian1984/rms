package com.dao.mapc.ecbs;

import com.dao.mapf.pojo.map.Point;

/**
 * @author Mireille
 * @date 2025 09
 */

public class Constraint {
    public final String agentId;
    public final Point location;
    public final int time;

    public Constraint(String agentId, Point location, int time) {
        this.agentId = agentId;
        this.location = location;
        this.time = time;
    }
}