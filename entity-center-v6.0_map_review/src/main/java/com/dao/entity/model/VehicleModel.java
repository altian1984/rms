package com.dao.entity.model;

import com.dao.common.BasicConstant;
import com.dao.common.CancelTaskTypeEnum;
import com.dao.entity.action.ActionTemplate;
import com.dao.entity.adapter.ActionTime;
import com.dao.entity.adapter.VehicleCommand;
import com.dao.entity.common.CustomParameter;
import com.dao.entity.geometry.Dimension;
import com.dao.entity.geometry.GeoModel;
import com.dao.entity.vehicle.ContainerType;
import com.dao.entity.vehicle.Vehicle;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 小车规格
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoVehicleModel")
@Component("VehicleModel")
public class VehicleModel implements Serializable {
    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    private String code;

    private String name;

    private String key;

    private Integer siteId;

    /**
     * 图标
     */
    private String icon;

    /**
     * 3d图标
     */
    private String icon3D;

    /**
     * 物理模型
     */
    private GeoModel geoModel;
    private Dimension disPlayDimension;
    private String coordinateSystemType="R";
    private String locationPrefix="";
    /**
     * 适配器类型（不可省缺）
     */
    private String adapterType;
    /**
     * 适配器类型翻译（不可省缺）
     */
    private String adapterTypeTranslation;
    private String vehicleType;
    private NaviDirectionType naviDirectionType = NaviDirectionType.FORWARD_DIRECTION;

    //支持的容器类型
    private ContainerType containerType;

    private Boolean canRestStorage = false;
    /**
     * 支持的载具规格
     */
    private List<String> supportLoadModels;

    @Transient
    private List<String> supportLoadTypes;
    /**
     * 工装模型
     */
    private FixTureModel fixTureModel;
    /**
     * 动作模型
     */
    private ActionTemplate actionTemplate;
    /**
     * 动作时间
     */
    List<ActionTime> actionTimes;
    /**
     * 支持的命令
     */
    List<VehicleCommand> supportCommands;
    /**
     * 是否预置
     */
    private Boolean defaultStatus = true;

    private String version; // 版本

    private String manufacturer; // 厂商

    private Map<String,Object> additional;

    private List<String> supportMapIds;

    /**
     * 取消方式
     */
    private CancelTaskTypeEnum cancelType;
    /**
     * 充电时间（0到100%）/min
     */
    private Long chargeTimeConsume;
    /**
     * 工作续航/h
     */
    private Double actionBatteryLife;
    /**
     * 空闲续航/h
     */
    private Double idleBatteryLife;

    /**
     * 充电方式
     * battery-查看电量
     * all-查看电量电压
     * none-无需充电
     */
    private String chargerType;

    /**
     * 是否预制
     */
    private boolean predefined = false;

    /**
     * 锁格最长距离
     */
    private int maxLockLength = 6000;

    /**
     * 锁格最大点数
     */
    private int maxLockLocations = 5;

    /**
     * 前多少个锁格无视最长距离限制
     */
    private int lockLocationsIgnoreLength = 1;

    /**
     * 交通优先级 1-99 1最小99最大
     */
    private int trafficPriority = 1;

    /**
     * 载具是否在车体内部,在内部不需要独立增加载具面积锁格
     */
    private boolean isLoadInside = true;
    /**
     * 速度参数
     */
    private VehicleModelSpeedParameter speedParameter;
    /**
     * 自定义参数
     */
    private List<CustomParameter> customParameters;
    /**
     * 是否允许旋转
     */
    private Boolean allowTurn = true;
    /**
     * 角度误差范围/˚
     */
    private Double angleDeviationRange = 3.0D;


    public String getAdapterType(Vehicle vehicle) {
        Boolean isSimulator = false;
        if(vehicle != null){
            isSimulator = vehicle.getIsSimulator();
        }
        if(isSimulator != null && isSimulator){
            return BasicConstant.SIMULATOR;
        }
        if(StringUtils.isEmpty(adapterType)){
            return BasicConstant.SIMULATOR;
        }
        return adapterType;
    }

    public boolean needCheckCharge(){
        return chargerType != null && !"none".equals(chargerType);
    }
}