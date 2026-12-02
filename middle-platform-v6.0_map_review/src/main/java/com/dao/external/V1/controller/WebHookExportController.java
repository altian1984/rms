package com.dao.external.V1.controller;

import com.dao.common.ChargerStatusEnum;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.entity.path.TaskStatus;
import com.dao.sysaction.dto.EventMessageDTO;
import com.dao.webhook.dto.*;
import com.dao.webhook.entity.EventType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.*;

/**
 * webHook订阅事件字段说明
 */
@RestController()
@RequestMapping("/WebHookExportController")
public class WebHookExportController {

    /**
     * 载具变化字段说明
     * @return
     */
    @GetMapping("/LoadChangeTopic")
    public ResponseEntity<LoadChangePushDTO> LoadChangeTopic(){
        LoadChangePushDTO loadChangePushDTO = new LoadChangePushDTO();
        loadChangePushDTO.setTaskId("638ea570c4ba8d3c0e76ae5f");
        loadChangePushDTO.setOrderNumber("cst_RN14D2pW");
        loadChangePushDTO.setLoadCode("1");
        loadChangePushDTO.setLoadType("LOAD_TYPE_LatentJackingLoadType");
        loadChangePushDTO.setSourceCode("0");
        loadChangePushDTO.setSourceType("LATENT");
        loadChangePushDTO.setTargetCode("63");
        loadChangePushDTO.setTargetType("GROUND");
        loadChangePushDTO.setVehicleCode("11");
        loadChangePushDTO.setVehicleType("latent");
        loadChangePushDTO.setVehicleModel("latent");
        return new ResponseEntity<>(loadChangePushDTO, HttpStatus.OK);
    }

    /**
     *  储位变化字段说明
     * @return
     */
    @GetMapping("/storageChangeTopic")
    public ResponseEntity<StoreChangePushDTO> storageChangeTopic(){
        StoreChangePushDTO storeChangePushDTO = new StoreChangePushDTO();
        storeChangePushDTO.setStoreCode("Store_Group_1");
        storeChangePushDTO.setLoadCode("99");
        storeChangePushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
        return new ResponseEntity<>(storeChangePushDTO, HttpStatus.OK);
    }


    /**
     *  车辆电量变化字段说明
     * @return
     */
    @GetMapping("/vehicleBatteryChangeTopic")
    public ResponseEntity<VehicleBatteryPushDTO> vehicleBatteryChangeTopic(){
        VehicleBatteryPushDTO vehicleBatteryPushDTO = new VehicleBatteryPushDTO();
        vehicleBatteryPushDTO.setBattery(99);
        vehicleBatteryPushDTO.setVoltage((float) 51.3);
        vehicleBatteryPushDTO.setVehicleCode("1");
        vehicleBatteryPushDTO.setSiteId(SiteIdThreadLocalManager.getSiteId());
        return new ResponseEntity<>(vehicleBatteryPushDTO, HttpStatus.OK);
    }

    /**
     * 充电桩状态变化字段说明
     * @return
     */
    @GetMapping("/chargeStateChangeTopic")
    public ResponseEntity<ChargeStatePushDTO> chargeStateChangeTopic(){
        ChargeStatePushDTO chargeStatePushDTO = new ChargeStatePushDTO();
        chargeStatePushDTO.setChargerId(5);
        chargeStatePushDTO.setChargerStatusEnum(ChargerStatusEnum.CHARGING);
        return new ResponseEntity<>(chargeStatePushDTO, HttpStatus.OK);
    }

    /**
     *  任务状态变化字段说明
     * @return
     */
    @GetMapping("/taskStatusChangeTopic")
    public ResponseEntity<TaskStatePushDTO> taskStatusChangeTopic(){
        TaskStatePushDTO taskStatePushDTO = new TaskStatePushDTO();
        taskStatePushDTO.setTaskStatus(TaskStatus.Executing);
        List<Integer> targetCells = new ArrayList<>();
        targetCells.add(100);
        targetCells.add(89);
        //taskStatePushDTO.setTargetCell(targetCells);
        taskStatePushDTO.setTaskId("62e0b1723081276a18555bed");
        taskStatePushDTO.setVehicleCode("1");
        taskStatePushDTO.setCustomOrderCode("EMPTY_RUN");
        return new ResponseEntity<>(taskStatePushDTO, HttpStatus.OK);
    }

    /**
     * 事件消息字段说明
     * @return
     */
    @GetMapping("/eventMessageTopic")
    public ResponseEntity<EventMessageDTO> eventMessageTopic(){
        EventMessageDTO eventMessageDTO = new EventMessageDTO();
        eventMessageDTO.setLocationId("100");
        eventMessageDTO.setVehicleCode("1");
        eventMessageDTO.setTaskId("62e0b1723081276a18555bea");
        eventMessageDTO.setStepTaskId("2");
        eventMessageDTO.setLoadCodes(Arrays.asList("235","7593"));
        Map map = new HashMap();
        map.put("235", 0);
        map.put("7593", 180);
        eventMessageDTO.setLoadAngle(map);
        eventMessageDTO.setEventType(EventType.CELL_EVENT);
        return new ResponseEntity<>(eventMessageDTO, HttpStatus.OK);
    }

    /**
     *暂停事件字段说明
     * @return
     */
    @GetMapping("/pauseEventTopic")
    public ResponseEntity<EventMessageDTO> pauseEventTopic(){
        EventMessageDTO eventMessageDTO = new EventMessageDTO();
        eventMessageDTO.setLocationId("100");
        eventMessageDTO.setVehicleCode("1");
        eventMessageDTO.setTaskId("62e0b1723081276a18555bea");
        eventMessageDTO.setLoadCodes(Arrays.asList("235","7593"));
        eventMessageDTO.setEventType(EventType.CELL_EVENT);
        return new ResponseEntity<>(eventMessageDTO, HttpStatus.OK);
    }
}
