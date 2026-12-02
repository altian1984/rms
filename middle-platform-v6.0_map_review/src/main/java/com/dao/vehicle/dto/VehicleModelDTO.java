package com.dao.vehicle.dto;

import com.dao.common.CancelTaskTypeEnum;
import com.dao.entity.action.ActionTemplate;
import com.dao.entity.adapter.VehicleCommand;
import com.dao.entity.common.CustomParameter;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.model.FixTureModel;
import com.dao.entity.model.VehicleModelSpeedParameter;
import com.dao.entity.vehicle.ContainerType;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class VehicleModelDTO {

    private String id;
    private String code;

    private String name;
    /**
     * 图标
     */
    private String icon;
    /**
     * 3d图标
     */
    private String icon3D;
    /**
     * 尺寸
     */
    private Dimension dimension;

    /**
     * 车型
     */
    private String vehicleType;

    private Boolean canRestStorage;
    /**
     * 适配器类型
     */
    private String adapterType;
    /**
     * 精确仿真状态
     */
    private Boolean accurateSimulateStatus;
    /**
     * 支持的载具规格
     */
    private List<String> supportLoadModels;
    /**
     * 工装模型
     */
    private FixTureModel fixTureModel;
    /**
     * 动作模型
     */
    private ActionTemplate actionTemplate;
    /**
     * 支持的命令
     */
    private List<VehicleCommand> supportCommands;

    private List<String> supportMapIds;

    private ContainerType containerType;
    /**
     * 图标尺寸
     */
    private Map<String, Object> additional;
    /**
     * 取消方式
     */
    private CancelTaskTypeEnum  cancelType;
    /**
     * 充电时间（0到100%）/min
     */
    private Long                chargeTimeConsume;
    /**
     * 工作续航/h
     */
    private Double actionBatteryLife;
    /**
     * 空闲续航/h
     */
    private Double                     idleBatteryLife;
    /**
     * 速度参数
     */
    private VehicleModelSpeedParameter speedParameter;
    /**
     * 自定义参数
     */
    private List<CustomParameter>      customParameters;
    /**
     * 是否允许旋转
     */
    private Boolean                    allowTurn;
}
