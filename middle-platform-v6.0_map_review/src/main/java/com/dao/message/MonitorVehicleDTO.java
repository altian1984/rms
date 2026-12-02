package com.dao.message;


import com.dao.entity.vehicle.ActionProgress;
import com.dao.entity.vehicle.Container;
import com.dao.entity.vehicle.status.VehicleStatus;
import com.dao.alert.entity.AlertItemLevel;
import com.dao.entity.vehicle.status.OnlineStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MonitorVehicleDTO {
    String rId;
    String r;
    String rT;

    String lcd;

    /**
     * 当前方向
     */
    Integer rD;

    //导航角度
    Integer nRd;

    /**
     * 逻辑区id
     */
    String a;

    /**
     * 地图id
     */
    String mp;

    /**
     * 载具
     */
    List<L> l;


    /**
     * Idle -1,//空闲
     StandBy 0,//待命
     Working 1,//执行任务 具体执行的任务用其他字段标识
     Charging 2,//充电
     Error 3,//无任务不可用
     Connecting 4;//无任务连接中
     */
    Integer s;

    /**
     * 1 //在线
     * -1//离线
     */
    Integer ol;


    Integer x;

    Integer nx;

    Integer y;

    Integer ny;

    /**
     * 是否维护
     */
    Boolean m;

    /**
     * 电池电量
     */
    Float b;

    /**
     * 品牌
     */
    String bd;


    //hasPod
    private Boolean hp;

    private List<Container> containers;

    private Boolean t;//是否高温状态

    /**
     * 是否手动(自动分车)
     */
    private Boolean mly;

    /**
     * 是否手自动充电
     */
    private Boolean ac;
    // 0 无错误 1 error错误 2 warn错误 3 info错误
    private Integer e;

    //小车图标
    private String ic;

    //小车3D图标
    private String ic3;

    //坐标系类型，左手还是右手
    private String cs;

    //小车型号（暂时使用）
    private String mt;

    private Map<String,AP> ap;

    //速度
    private Integer sp;

    private String time;

    public void setError(AlertItemLevel alertItemLevel){
        if(AlertItemLevel.ERROR.equals(alertItemLevel)){
            this.e = 1;
        }else if(AlertItemLevel.WARN.equals(alertItemLevel)){
            this.e = 2;
        }else if(AlertItemLevel.INFO.equals(alertItemLevel)){
            this.e = 3;
        }else{
            this.e = 0;
        }
    }

    public void setStatus(VehicleStatus vehicleStatus, OnlineStatus onlineStatus){
        if(OnlineStatus.OFFLINE.equals(onlineStatus)){
            this.ol = -1;
        }else{
            this.ol = 1;
        }
        if(vehicleStatus.equals(VehicleStatus.Idle)){
            this.s = -1;
        }else if(vehicleStatus.equals(VehicleStatus.StandBy)){
            this.s = 0;
        }else if(vehicleStatus.equals(VehicleStatus.Working)){
            this.s = 1;
        }else if(vehicleStatus.equals(VehicleStatus.Charging)){
            this.s = 2;
        }else if(vehicleStatus.equals(VehicleStatus.Error)){
            this.s = 3;
        }else if(vehicleStatus.equals(VehicleStatus.Connecting)){
            this.s = 4;
        }
    }

    public void setL(List<Container> containers){
        if(containers != null){
            List<L> ls = new ArrayList<>();
            for (Container container : containers){
                L l = new L();
                l.l = container.getLoadCode();
                l.lUniId = container.getLoadUniqueId();
                l.lA = container.getLoadAngle();
                l.i = container.getIndex();
                ls.add(l);
            }
            this.l = ls;
        }
    }

    public void setAP(Map<String, ActionProgress> actionProgressMap){
        if(actionProgressMap != null){
            Map<String,AP> apMap = new HashMap<>();
            for(Map.Entry<String,ActionProgress> actionProgressEntry : actionProgressMap.entrySet()){
                String key = actionProgressEntry.getKey();
                ActionProgress actionProgress = actionProgressEntry.getValue();
                if(actionProgress != null){
                    AP ap = new AP();
                    ap.aN = actionProgress.getActionName();
                    ap.sT = actionProgress.getStartTime();
                    ap.nT = actionProgress.getNeedTime();
                    ap.eT = actionProgress.getElapsedTime();
                    ap.p = actionProgress.getPercentage();
                    apMap.put(key,ap);
                }
            }
            this.ap = apMap;
        }
    }

    static class L{
        String l;
        String lUniId;
        Integer lA;
        Integer i;
    }

    static class AP{
        String aN; // 动作名称
        long sT; // 开始时间
        long nT; // 需要的时间
        long eT; // 已经运行的时间
        float p; // 运行百分比
    }
}