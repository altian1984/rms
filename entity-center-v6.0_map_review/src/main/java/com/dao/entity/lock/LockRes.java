package com.dao.entity.lock;

import com.dao.dto.task.vda5050.OrderStep;

import java.util.LinkedList;
import java.util.List;

/**
 * 返回锁格的结果
 * @author Jie.Tan
 * @date 2022/2/8 7:35 PM
 */
public class LockRes {
    private int code; // 0 是成功或者部分成功，非0是完全失败
    private String msg;
    private Process process;

    private List<LockCell> conflictCells; // 冲突的锁格
    private List<LockCell> lockCells; // 锁格list
    private List<LoadGeoModel> conflictLoads;
    private OrderStep orderStep; // 最后一次成功锁格的信息
    private boolean isOrderStepUpdate; // 是否更新了锁格

//    private PathNode pathNode; // 遇到的路径节点
//    private PathStep failedPathStep; // 有碰撞的步骤
//    private PathStep successPathStep; // 成功的步骤

    public LockRes() {
        this.code = 0;
        this.msg = "";
    }

    public LockRes(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }

    public LockRes(int code, String msg, List<LockCell> conflictCells) {
        this.code = code;
        this.msg = msg;
        this.conflictCells = conflictCells;
    }

//    public PathNode getPathNode() {
//        return pathNode;
//    }
//
//    public void setPathNode(PathNode pathNode) {
//        this.pathNode = pathNode;
//    }

    public int getCode() {
        return code;
    }

    public String getMsg() {
        return msg;
    }

    public List<LockCell> getConflictCells() {
        return conflictCells;
    }

    public List<LockCell> getLockCells() {
        return lockCells;
    }

    public OrderStep getOrderStep() {
        return orderStep;
    }

    public void setOrderStep(OrderStep orderStep) {
        this.orderStep = orderStep;
    }

    public void setConflictCells(List<LockCell> conflictCells) {
        this.conflictCells = conflictCells;
    }

    public void setLockCells(List<LockCell> lockCells) {
        this.lockCells = lockCells;
    }

    public boolean isOrderStepUpdate() {
        return isOrderStepUpdate;
    }

    public void setOrderStepUpdate(boolean orderStepUpdate) {
        isOrderStepUpdate = orderStepUpdate;
    }

    /**
     * 获取冲突的小车ID
     * @return
     */
    public List<String> getConflictVehicleUniqueIds() {
        List<String> res = new LinkedList<>();
        if (conflictCells != null) {
            for (int i = 0; i < conflictCells.size(); i++) {
                LockCell cell = conflictCells.get(i);
                res.add(cell.getVehicleUniqueId());
            }
        }
        return res;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public void setMsg(String msg) {
        this.msg = msg;
    }

    public Process getProcess() {
        return process;
    }

    public void setProcess(Process process) {
        this.process = process;
    }

    public List<LoadGeoModel> getConflictLoads() {
        return conflictLoads;
    }

    public void setConflictLoads(List<LoadGeoModel> conflictLoads) {
        this.conflictLoads = conflictLoads;
    }

//    public PathStep getFailedPathStep() {
//        return failedPathStep;
//    }
//
//    public void setFailedPathStep(PathStep failedPathStep) {
//        this.failedPathStep = failedPathStep;
//    }
//
//    public PathStep getSuccessPathStep() {
//        return successPathStep;
//    }
//
//    public void setSuccessPathStep(PathStep successPathStep) {
//        this.successPathStep = successPathStep;
//    }
}
