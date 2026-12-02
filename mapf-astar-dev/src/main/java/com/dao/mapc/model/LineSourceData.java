package com.dao.mapc.model;

import com.dao.mapf.pojo.map.Point;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2025/1/15 15:21
 */
@Data
@NoArgsConstructor
public class LineSourceData {

    String lineId;
    Point source;
    Point target;
    Double cost;

    public LineSourceData(Point source, Point target, Double cost) {
        this.source = source;
        this.target = target;
        this.cost = cost;
    }

    public LineSourceData(String lineId, Point source, Point target, Double cost) {
        this.lineId = lineId;
        this.source = source;
        this.target = target;
        this.cost = cost;
    }
}
