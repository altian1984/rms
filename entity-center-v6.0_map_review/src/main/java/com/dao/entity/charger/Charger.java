package com.dao.entity.charger;

import com.dao.common.ChargerStatusEnum;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 充电桩
 *
 * @author: Wallen
 * @date: 2022/5/9 16:56
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoCharger")
public class Charger extends BaseEntity {
    private static final long serialVersionUID = 1L;
    @Id
    private String id;
    /**
     * 充电桩硬件ID，为保证唯一，不要取用这个，使用id
     */
    private String chargerId;

    /**
     * siteId
     */
    private Integer siteId;
    /**
     * 适配器
     */
    private String adapterType;
    /**
     * 充电桩类型
     */
    private Integer type;
    private LocalDateTime lastTime;
    /**
     * 登陆上来时间
     */
    private LocalDateTime addTime;

    /**
     * 电池类型
     */
    private Integer batteryType;
    /**
     * 状态：ChargerStatus
     */
    private ChargerStatusEnum chargerStatus;
    /**
     * 充电桩内部温度
     */
    private Integer temperature;
    /**
     * 当前电流
     */
    private BigDecimal currentElectricity;
    /**
     * 当前电压
     */
    private BigDecimal currentVoltage;
    /**
     * 设备连接ip
     */
    private String ip;
    /**
     * 设备连接端口
     */
    private Integer port;

    private Map<String, Object> otherProperties = new HashMap<>();
    /**
     * 是否可用
     */
    private Boolean disabled = true;
    /**
     * 是否离线
     */
    private Boolean offlineStatus = false;
    /**
     * 是否注册
     */
    private Boolean register = false;
    /**
     * 绑定的地图充电桩code
     */
    private String mapChargerCode;
    /**
     * 开始充电下发的充电电流
     */
    @Transient
    private BigDecimal distributeElectricity;
    /**
     * 开始充电下发的充电电压
     */
    @Transient
    private BigDecimal distributeVoltage;
    /**
     * 开始充电下发时间
     */
    @Transient
    private LocalDateTime distributeTime;

    /**
     * 获取最高等级的状态
     *
     * @return
     */
    public ChargerStatusEnum getMergeStatus(){
        if (this.getDisabled() || this.getOfflineStatus()) {
            return ChargerStatusEnum.UNREADY;
        }
        if (ChargerStatusEnum.LINKED.equals(this.getChargerStatus())) {
            //对接中和对接完成，都认为是对接状态
            return ChargerStatusEnum.LINKING;
        } else {
            return this.getChargerStatus();
        }
    }
}
