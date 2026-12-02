package com.dao.device.adapter;

import com.dao.device.dto.PlcScanInfo;
import com.dao.entity.device.DeviceEntity;
import com.dao.entity.device.connect.PLCAddressOperateType;
import com.dao.entity.device.connect.PLCConnectionInfo;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.memory.CommonSiteMemory;
import com.dao.traffic.PathActionTask;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;
import java.util.concurrent.ExecutionException;

@Data
public abstract class AbstractDeviceAdapter {

    /**
     * 属性信息只在内存中查询，无需保存数据库
     */
    public String name; //适配器类型

    public String connectType;      //EMBEDDED, REMOTE，PROXY  TODO ENUM

    public String IP;

    public String port;

    public String code;

    String deviceTypeCode;

    /*
       多个局域网内代理
     */
    List<DeviceAdapterProxy> deviceAdapterProxyList = new ArrayList<>();


    /**
     * 保存当前适配器管理的 设备， String 为deviceID。
     */
    Map<String, DeviceEntity> deviceEntityMap = new NullSafeConcurrentMap<>();


    //TODO 启动监听

    /**
     * 监听设备
     */
    public void listenConnection() {

    }

    //TODO  发现 本质就是 按要求 扫描和连接设备

    /**
     * 扫描并连接设备
     */
    public abstract PLCConnectionInfo scanAndConnection(PlcScanInfo plcScanInfo);


    public abstract PLCConnectionInfo updateConnectInfo(PLCConnectionInfo pLCConnectionInfo);

    public abstract Boolean judgeExist(Map<String, Object> params);
    /**
     * 获取connectMap key 用于内存设置
     */
    public abstract String getConnectKey(PLCConnectionInfo plcConnectionInfo);

    /**
     * 适配器心跳机制，周期更新适配器信息，如果信号强度，局域网proxy信息等
     */
    public abstract void adapterHeartBeat();

    /**
     * 设备心跳机制，周期更新适设备信息
     */
    public abstract void deviceHeartBeat();

    public abstract Short readWriteDispatcher(String plcId, int address, int quantity, int value, String identifier, PLCAddressOperateType type) throws Exception;

    public abstract VehicleAction buildNodeAction(OrderNode orderNode, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask, DeviceEntity device);

    public abstract VehicleAction buildEdgeAction(OrderEdge orderEdge, VehicleAction vehicleAction, CommonSiteMemory commonSiteMemory, PathActionTask pathActionTask);


    //TODO 高可用模式


    //TODO 适配器自动扫描 调用这个加入设备，

    //TODO 1，如果是服务端，则启动端口监听，如有设备连上，则更新到DeviceEntity 列表 新设备信号 等状态信息


    //TODO 2，如果是客户端，主动连接设备，则需要周期性的对 ignore 为false的，设备周期尝试连接。并更新设备信号  等状态信息
    public void actionHandle(CommonSiteMemory commonSiteMemory, DeviceEntity deviceEntity, VehicleAction vehicleAction, String taskId) throws ExecutionException, InterruptedException {
    }

    public void actionCancel(CommonSiteMemory commonSiteMemory, DeviceEntity deviceEntity, VehicleAction vehicleAction, String taskId){

    }
}
