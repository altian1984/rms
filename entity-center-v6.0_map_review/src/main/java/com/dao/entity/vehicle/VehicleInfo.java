package com.dao.entity.vehicle;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoVehicleInfo")
public class VehicleInfo extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @Program(code = "id",name = "id",desc = "小车唯一id")
    private String id;

    @Program(code = "areaCode",name = "areaCode",desc = "小车当前区域")
    private String areaCode;

    private String currentMapId;

    private Boolean isEmpty = true;

    @Program(code = "currentLocationId",name = "currentLocationId",desc = "小车当前地图点位")
    private String currentLocationId;

    @Program(code = "currentNaviId",name = "currentNaviId",desc = "小车当前导航点位")
    private String currentNaviId;

    @Program(code = "x",name = "x",desc = "小车地图x坐标",type = ProgramConstant.INTEGER)
    private Integer x;

    @Program(code = "y",name = "y",desc = "小车地图y坐标",type = ProgramConstant.INTEGER)
    private Integer y;

    @Program(code = "nx",name = "nx",desc = "小车导航x坐标",type = ProgramConstant.INTEGER)
    private Integer nx;

    @Program(code = "ny",name = "ny",desc = "小车导航y坐标",type = ProgramConstant.INTEGER)
    private Integer ny;

    @Program(code = "battery",name = "battery",desc = "小车电量",type = ProgramConstant.INTEGER)
    private Float battery;

    @Program(code = "batteryVoltage",name = "batteryVoltage",desc = "小车电压",type = ProgramConstant.INTEGER)
    private Float batteryVoltage;

    @Program(code = "batteryTemperature",name = "batteryTemperature",desc = "小车电池温度",type = ProgramConstant.INTEGER)
    private Float batteryTemperature;

    @Program(code = "direction",name = "direction",desc = "小车角度",type = ProgramConstant.INTEGER)
    private Integer direction;

    @Program(code = "naviDirection",name = "naviDirection",desc = "小车导航角度",type = ProgramConstant.INTEGER)
    private Integer naviDirection;

    //容器
    @Program(code = "containers",name = "containers",desc = "container数组",type = ProgramConstant.LIST)
    private List<Container> containers = new ArrayList<>();

    private Integer speed = 0;

    private Short level;

    private Boolean isShowPod = true;
    /**
     * 创建时间
     */
    private long timeStamp;

    /**
     * 到点时间 两次相同则不修改
     */
    private long arriveTime;

    /**
     * 任务剩余时间/ms
     */
    private long taskRemainTime;

    /**
     * 热度值 0-100 0最冷，100最热
     */
    private int heatLevel;

    /**
     * 满置率 0-100 0空载，100满载
     */
    private int fullLoadRate;

    private Map<String, ActionProgress> actionProgressMap;

    /**
     * 登陆需要锁格
     */
    private boolean loginNeedLock = true;

    /**
     * 小车模型id
     */
    private String toolingModelId;

    /**
     * 路径计算时间
     */
    private long pathCalculateTime;

    /**
     * 锁格优先级
     */
    private int lockPriority;

    /**
     * 适配器上报容器信息更新
     * @param containers
     */
    public void updateVehicleContainers(List<Container> containers){
        if (this.containers == null){
            this.containers = new ArrayList<>();
        }
        if(containers != null){
            for (Container container : containers){
                Integer index = container.getIndex();
                if(index == null || index >= this.containers.size()){
                    continue;
                }
                this.containers.set(index,container);
            }
        }
    }
}
