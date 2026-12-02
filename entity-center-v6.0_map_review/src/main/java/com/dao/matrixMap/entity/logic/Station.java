package com.dao.matrixMap.entity.logic;


import com.dao.common.ProgramConstant;
import com.dao.common.Status;
import com.dao.common.Program;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.resource.MemberDTO;
import lombok.Data;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@Program(code = "station",name = "station",desc = "站点信息",type = ProgramConstant.OBJECT)
public class Station implements Serializable {

    private static final long serialVersionUID = 1L;

    @Program(code = "id",name = "id",desc = "站点唯一id")
    private String id;

    @Program(code = "name",name = "name",desc = "站点名称")
    private String name;

    @Program(code = "code",name = "code",desc = "站点code")
    private String code;

    @Program(code = "angle",name = "angle",desc = "站点角度")
    private Integer angle;

    private Integer nangle;

    @Program(code = "vehicleAngle",name = "vehicleAngle",desc = "小车到站点车头角度")
    private Integer vehicleAngle;

    private Integer x;

    private Integer y;

    @Program(code = "customType",name = "customType",desc = "站点类型")
    private String customType = StationType.COMMON.toString();

    @Program(code = "stopLocationId",name = "stopLocationId",desc = "站点点位")
    private String stopLocationId;

    //入站点
    private String arriveStationLocation;

    //准备入站点
    private String prepareArriveStationLocation;

    //出站点
    private String outStationLocation;

    private String icon = "work_station";

    private Integer iconAngle;

    private Integer offset;

    private Integer iconWidth;

    private Integer iconHeight;

    @Program(code = "stationStatus",name = "stationStatus",desc = "站点状态")
    private Status stationStatus = Status.STOP;

    private boolean hasStatus = true;

    /**
     * 站点高度
     */
    private Integer height;

    @Transient
    private List<String> waitLocations;

    /**
     * 站点最大接pod数量
     */
    private Integer maxPod;

    /**
     * 工作站分组code
     */
    private String groupCode;

    /**
     * 站点频率
     */
    private Long stationFrequency;

    /**
     * 站点任务在途数量
     */
    private Integer taskNumber;

    /**
     * 站点最大分车数
     */
    private Integer maxVehicle = 10;


    private Integer fetchOffset = 0;

    @Program(code = "additionInfo",name = "additionInfo",desc = "站点附加信息",type = ProgramConstant.MAP)
    private Map<String,Object> additionInfo;

    public Integer getVehicleAngle(){
        if(this.vehicleAngle != null){
            return this.vehicleAngle;
        }else{
            if(additionInfo != null && additionInfo.containsKey("vehicleAngle")){
                return Double.valueOf(String.valueOf(additionInfo.get("vehicleAngle"))).intValue();
            }
        }
        return null;
    }

    public Status getStationStatus(){
        if(hasStatus){
            return stationStatus;
        }else{
            return Status.START;
        }
    }
}
