package com.dao.dto.msg;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.entity.vehicle.ActionProgress;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.VehicleBaseInfo;
import lombok.Data;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author：wangrifeng
 * @date: 2020/4/2
 */
@Data
public class VehicleStatusDTO extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 导航点位
     */
    String currentNaviId;

    String locationId;

    String edgeId;

    Integer angle;
    /**
     * 导航角度
     */
    Integer nAngle;

    Integer x;//地址码信息，X坐标，2字节有符号整数

    Integer y;//地址码信息，Y坐标，2字节有符号整数

    Integer nx;

    Integer ny;
    /**
     * 电量：一半电量时值为50.0
     */
    Float battery;

    Float batteryVoltage;//电压

    Float batteryTemperature;//电池温度

    /**
     * 容器
     * 更新载具的时候不能传空，如果放下载具，需要new Container(),除了index其他不set值或者set null
     */
    List<Container> containers;

    VehicleBaseInfo baseInfo;

    Boolean isSimulator = false;

    String brand;

    long updateTime;

    //发现方式
    String findType;

    //发现参数
    Map<String,String> findParams;

    Map<String, ActionProgress> actionProgressMap;

    long speed;

    String areaCode;

    String mapId;

    boolean loginNeedLock = true;

    String adapterType;

    Map<String, String> others;

    /**
     * 查询或者初始化baseInfo中的otherInfo
     *
     * @return
     */
    public Map<String,String> getOrInitOtherInfo(){
        if(baseInfo == null) {
            baseInfo = new VehicleBaseInfo();
        }
        Map<String, String> otherInfo = baseInfo.getOtherInfo();
        if (otherInfo == null) {
            otherInfo = new HashMap<>();
        }
        return otherInfo;
    }

    /**
     * 查询baseInfo中的otherInfo对应的value值
     *
     * @param key
     * @return
     */
    public String getOtherInfoValue(String key){
        if(baseInfo == null || baseInfo.getOtherInfo() == null){
            return null;
        }
        return baseInfo.getOtherInfo().get(key);
    }
}