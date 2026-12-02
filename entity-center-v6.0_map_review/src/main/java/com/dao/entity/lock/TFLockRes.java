package com.dao.entity.lock;

import lombok.Data;

import java.util.*;

/**
 * @author Jie.Tan
 * @date 2024/11/19 16:02
 */
@Data
public class TFLockRes {
    private int code; // 0 是成功或者部分成功，非0是完全失败
    private String msg;

    private List<TFCell> requestCells = new ArrayList<>(); // 需要添加的锁格
    private List<TFCell> conflictCells = new ArrayList<>(); // 已存在发生碰撞的锁格

    public TFLockRes() {
        this.code = 0;
        this.msg = "success";
    }

    public TFLockRes(TFCell requestCell, List<TFCell> conflictCells) {
        this.code = 1;
        this.msg = "failed";
        this.requestCells = Collections.singletonList(requestCell);
        this.conflictCells = conflictCells;
    }

    public TFLockRes(List<TFCell> requestCells, List<TFCell> conflictCells) {
        this.code = 1;
        this.msg = "failed";
        this.requestCells = requestCells;
        this.conflictCells = conflictCells;
    }


}
