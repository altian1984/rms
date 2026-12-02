package com.dao.mapc;

import com.dao.dto.msg.VehicleStatusDTO;
import com.dao.mapc.util.MyUtil;
import com.google.gson.Gson;
import io.vertx.core.Vertx;
import org.springframework.util.StringUtils;

/**
 * @author Jie.Tan
 * @date 2025/1/6 15:17
 */
public class CSingleton {

    public static Vertx vertx = Vertx.vertx();

    public static Gson gson = new Gson();

    public static void publishVehicleStatus(VehicleStatusDTO vehicleStatusDTO) {
        Integer siteId = vehicleStatusDTO.getSiteId();
        String areaCode = vehicleStatusDTO.getAreaCode();
        if (siteId != null && !StringUtils.isEmpty(areaCode)) {
            String name = MyUtil.getNameBySiteAndArea(siteId, areaCode);
            NodeRecord nodeRecord = new NodeRecord();
            nodeRecord.setNodeId(vehicleStatusDTO.getLocationId());
            nodeRecord.setVehicleId(vehicleStatusDTO.getVehicleCode());
            nodeRecord.setAtTime(System.currentTimeMillis());
            CSingleton.vertx.eventBus().publish(name, CSingleton.gson.toJson(nodeRecord));
        }
    }

}
