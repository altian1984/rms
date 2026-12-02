package com.dao.charger.dto;

import com.dao.entity.charger.Charger;
import com.dao.common.ChargerStatusEnum;
import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.matrixMap.entity.charger.MapCharger;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author：wallen
 * @date: 2021/7/14
 */
@Data
@NoArgsConstructor
public class ChargerMemoryDTO extends VehicleBaseDTO implements Comparable<ChargerMemoryDTO>{
    private String id;

    private String name;

    private Integer hardwareId;

    private ChargerStatusEnum chargerStatus;

    private Integer type;

    private Boolean disabled = false;

    /**
     * 充电桩硬件版本
     */
    private String hardwareVersion;

    /**
     * 充电桩软件版本
     */
    private String softwareVersion;

    /**
     * 充电桩上报状态
     */
    private String chargerReportStatus;

    /**
     * 充电桩当前充电的电池类型
     */
    private Integer batteryType;

    /**
     * 充电桩温度
     */
    private Integer chargerTemperature;

    /**
     * 充电桩的当前电流
     */
    private Integer currentElectricity = 0;

    /**
     * 充电桩当前充电的最大电流
     */
    private Integer maxChargerElectricity;

    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;
    /**
     * 地图ID
     */
    private String mapId;

    private String areaCode;

    /**
     * 发送清除故障的时间
     */
    private LocalDateTime sendClearErrorTime;

    /**
     * 充电桩当前的电流系数
     */
    private Double currentCoefficient = 0.0;

    /**
     * 最新通信时间戳
     */
    private Long messageTimestamp;

    /**
     * 锁定充电中的小车
     */
    private String vehicleCode;

    private String vehicleType;

    private String vehicleModel;

    //wcs用
    private MapCharger mapCharger;

    /**
     * 充电桩优先级和距离打分
     */
    private long score;

    public static ChargerMemoryDTO parseDTO(Charger charger) {
        ChargerMemoryDTO dto = new ChargerMemoryDTO();
        if (charger == null) {
            return dto;
        }
        dto.setId(charger.getId());
        /*dto.setName(charger.getName());
        dto.setHardwareId(charger.getHardwareId());
        if (charger.getStatus() != null) {
            dto.setStatus(charger.getStatus());
        }*/
        dto.setType(charger.getType());
        dto.setDisabled(charger.getDisabled());
        /*dto.setHardwareVersion(charger.getHardwareVersion());
        dto.setSoftwareVersion(charger.getSoftwareVersion());
        dto.setChargerReportStatus(charger.getChargerReportStatus());*/
        dto.setBatteryType(charger.getBatteryType());
        /*dto.setChargerTemperature(charger.getChargerTemperature());
        dto.setCurrentElectricity(charger.getCurrentElectricity());
        dto.setMaxChargerElectricity(charger.getMaxChargerElectricity());
        dto.setSendClearErrorTime(charger.getSendClearErrorTime());
        dto.setCurrentCoefficient(charger.getCurrentCoefficient());*/

        dto.setIp(charger.getIp());
        dto.setPort(charger.getPort());
        //dto.setMapId(charger.getMapId());
        dto.setSiteId(charger.getSiteId());
        return dto;
    }

    public static List<ChargerMemoryDTO> parseDTO(List<Charger> chargers) {
        List<ChargerMemoryDTO> dtos = new ArrayList<>();
        if (CollectionUtils.isEmpty(chargers)) {
            return Collections.EMPTY_LIST;
        }
        for (Charger charger : chargers) {
            dtos.add(parseDTO(charger));
        }
        return dtos;
    }

    @Override
    public int compareTo(ChargerMemoryDTO that) {
        long value = that.getScore() - this.getScore();
        if (value > 0) {
            return 1;
        }
        if (value < 0) {
            return -1;
        }
        return 0;
    }
}
