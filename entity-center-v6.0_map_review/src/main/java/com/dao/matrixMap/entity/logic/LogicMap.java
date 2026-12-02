package com.dao.matrixMap.entity.logic;


import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.common.SortType;
import com.dao.matrixMap.entity.DumpStation;
import com.dao.matrixMap.entity.Obstacle;
import com.dao.matrixMap.entity.RestCell;
import com.dao.matrixMap.entity.charger.MapCharger;
import com.dao.traffic.area.entity.LArea;
import com.dao.traffic.estop.entity.EStop;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Transient;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Program(code = "logicMap",name = "logicMap",desc = "逻辑区",type = ProgramConstant.OBJECT)
public class LogicMap implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 逻辑区名称
     */
    @Program(code = "areaName",name = "areaName",desc = "逻辑区名称")
    private String areaName;

    /**
     * 逻辑区名称
     */
    @Program(code = "areaCode",name = "areaCode",desc = "逻辑区code")
    private String areaCode;

    private Double height;

    private Map<String, LogicMapArea> mapList;

    //障碍物
    private List<Obstacle> obstacles;

    @Program(code = "restLocations",name = "restLocations",desc = "restCell数组，停车区",type = ProgramConstant.LIST)
    private List<RestCell> restLocations;

    @Transient
    private Map<String,RestCell> restLocationMap;

    @Program(code = "taskLocationIds",name = "taskLocationIds",desc = "接任务点",type = ProgramConstant.LIST)
    private List<String> taskLocationIds;

    @Program(code = "rotateLocationIds",name = "rotateLocationIds",desc = "旋转点",type = ProgramConstant.LIST)
    private List<String> rotateLocationIds;

    @Program(code = "safeAreaLocationIds",name = "safeAreaLocationIds",desc = "安全区",type = ProgramConstant.LIST)
    private List<String> safeAreaLocationIds;

    /**
     * 自动门
     */
    @Program(code = "automaticDoorList", name = "automaticDoorList", desc = "automaticDoor数组", type = ProgramConstant.LIST)
    private List<AutomaticDoor> automaticDoorList;

    /**
     * 抛货站
     */
    private List<DumpStation> dumpStations;

    //充电桩
    @Program(code = "chargerList",name = "chargerList",desc = "mapCharger数组,充电桩",type = ProgramConstant.LIST)
    private List<MapCharger> chargerList;

    @Transient
    private Map<String,MapCharger> chargerMap;

    private SortType chargerSortType;

    @Program(code = "stationList",name = "stationList",desc = "station数组,站点",type = ProgramConstant.LIST)
    private List<Station> stationList;

    @Transient
    private Map<String,Station> stationMap;

    private SortType stationSortType;

    private List<InterSite> interSiteList;

    //private List<StoreGroup> storeGroups;
    //紧急停止区域
    private List<EStop> emergencyStopFixedList;

    //背景
    private List<BackGround> backGround;

    private List<ZoneMarker> zoneMarker;

    //交通管控区域
    private List<LArea> lockAreaFixedList;


    private List<Label> labels;
    /**
     * 门架
     */
    private List<MapGantry> gantries;
}
