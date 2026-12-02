package com.dao.traffic.cbs.model;

import com.dao.mapc.arithmetic.NodePoint;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.traffic.PathActionTask;
import com.dao.util.NullSafeConcurrentMap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Mireille
 * @date 2025 08
 */

public class CBSSolution {

    String solutionID;

    Map<String, List<NodePoint>> solution = new NullSafeConcurrentMap<>();

    Map<String, AStarPathDTO> aStarPathDTOMap = new NullSafeConcurrentMap<>();

    private Map<String, PathActionTask> pathActionTaskMap = new NullSafeConcurrentMap<>();

    Map<String, List<NodePointDependency>> dependencies = new HashMap<>(); // 依赖关系

    private Integer siteId;

    private Long createTime = 0L;

    private Long updateTime = 0L;

    private Integer status = 0;

    public CBSSolution(String solutionID, Map<String, List<NodePoint>> solution, Map<String, AStarPathDTO> aStarPathDTOMap) {
        this.solutionID = solutionID;
        this.solution = solution;
        this.aStarPathDTOMap = aStarPathDTOMap;
    }


    public String getSolutionID() {
        return solutionID;
    }

    public void setSolutionID(String solutionID) {
        this.solutionID = solutionID;
    }

    public Map<String, List<NodePoint>> getSolution() {
        return solution;
    }

    public void setSolution(Map<String, List<NodePoint>> solution) {
        this.solution = solution;
    }

    public Map<String, AStarPathDTO> getaStarPathDTOMap() {
        return aStarPathDTOMap;
    }

    public void setaStarPathDTOMap(Map<String, AStarPathDTO> aStarPathDTOMap) {
        this.aStarPathDTOMap = aStarPathDTOMap;
    }

    public Integer getSiteId() {
        return siteId;
    }

    public void setSiteId(Integer siteId) {
        this.siteId = siteId;
    }

    public Long getCreateTime() {
        return createTime;
    }

    public void setCreateTime(Long createTime) {
        this.createTime = createTime;
    }

    public Long getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(Long updateTime) {
        this.updateTime = updateTime;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Map<String, PathActionTask> getPathActionTaskMap() {
        return pathActionTaskMap;
    }

    public void setPathActionTaskMap(Map<String, PathActionTask> pathActionTaskMap) {
        this.pathActionTaskMap = pathActionTaskMap;
    }

    public Map<String, List<NodePointDependency>> getDependencies() {
        return dependencies;
    }

    public void setDependencies(Map<String, List<NodePointDependency>> dependencies) {
        this.dependencies = dependencies;
    }
}
