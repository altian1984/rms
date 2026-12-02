package com.dao.entity.vehicle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ActionProgress implements Serializable {

    private static final long serialVersionUID = 1L;
    private String actionName; // 动作名称
    private long startTime; // 开始时间
    private long needTime; // 需要的时间
    private long elapsedTime; // 已经运行的时间
    private float percentage; // 运行百分比
    private Integer targetAngle;
}
