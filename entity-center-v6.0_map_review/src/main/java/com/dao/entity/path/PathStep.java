package com.dao.entity.path;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/3/25 1:37 PM
 */
@Data
@NoArgsConstructor
public class PathStep {
    Integer pathIndex;
    Integer actionIndex;

    public PathStep(Integer pathIndex, Integer actionIndex) {
        this.pathIndex = pathIndex;
        this.actionIndex = actionIndex;
    }

    public void setPathIndexAndActionIndex(Integer pathIndex, Integer actionIndex) {
        this.pathIndex = pathIndex;
        this.actionIndex = actionIndex;
    }

}
