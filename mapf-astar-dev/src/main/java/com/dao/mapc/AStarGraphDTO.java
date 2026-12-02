package com.dao.mapc;

import com.dao.mapf.pojo.map.GraphMap;

import java.time.LocalDateTime;

public class AStarGraphDTO {
    private GraphMap graphMap;

    private LocalDateTime updateTime;

    public GraphMap getGraphMap() {
        return graphMap;
    }

    public void setGraphMap(GraphMap graphMap) {
        this.graphMap = graphMap;
    }

    public LocalDateTime getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(LocalDateTime updateTime) {
        this.updateTime = updateTime;
    }
}
