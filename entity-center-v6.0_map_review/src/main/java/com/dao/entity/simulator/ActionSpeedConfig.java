package com.dao.entity.simulator;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/4/1
 */
@Data
@AllArgsConstructor
public class ActionSpeedConfig implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 起停花费时间 ms
     */
    private Integer startStopSpeed = 2000;

    /**
     * 加速度 mm/s^2
     */
    private Integer accelerateSpeed = 1000;

    /**
     * 减速度 mm/s^2
     */
    private Integer decelerateSpeed = 800;

    /**
     * 空车旋转 ms/°
     */
    private Integer vehicleEmptyRotateSpeed = 25;

    /**
     * 重车旋转 ms/°
     */
    private Integer vehicleHeavyRotateSpeed = 30;

    /**
     * 行驶 mm/s
     */
    private Map<String,Integer> runSpeed;

    public ActionSpeedConfig(){
        //todo 区分车类别给默认值
        this.runSpeed = new HashMap<>();
        this.runSpeed.put("1",500);
        this.runSpeed.put("2",800);
        this.runSpeed.put("3",1000);
        this.runSpeed.put("4",1200);
        this.runSpeed.put("5",1500);
        this.runSpeed.put("6",1800);
        this.runSpeed.put("7",2000);
        this.runSpeed.put("8",2200);
    }

}
