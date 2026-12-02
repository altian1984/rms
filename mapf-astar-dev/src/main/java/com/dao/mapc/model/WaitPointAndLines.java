package com.dao.mapc.model;

import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * @author Jie.Tan
 * @date 2025/1/20 17:04
 */
@Data
@NoArgsConstructor
public class WaitPointAndLines {
    Point point;
    List<Line> lines;
}
