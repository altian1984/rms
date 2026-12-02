package com.dao.dto.adapter.charger;

import com.dao.common.ChargerStatusChangeConstant;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 充电桩状态变化
 *
 * @author: Wallen
 * @date: 2022/5/12 11:04
 */
@Data
public class ChargerStatusChangeDTO {
    /**
     * 状态更新类型（必填）
     * {@link ChargerStatusChangeConstant}
     */
    private String statusChange;
    /**
     * 充电桩id（必填）
     */
    private String chargerId;
    /**
     * 充电桩类型（必填）
     */
    private String type;
    /**
     * 小车id（开始连接/结束充电 必填）
     */
    private String vehicleCode;
    /**
     * 电池类型（开始连接/开始充电/结束充电 必填）：0x01: 潜伏车(磷酸铁锂)，2: 潜伏车(三元锂)，3: 保留，4: 分拣车(磷酸铁锂)，5: 潜伏车1.2吨和料箱机器人(磷酸铁锂)
     */
    private String batteryType;
    /**
     * 电流-单位A（开始连接/开始充电/结束充电 必填）
     */
    private BigDecimal electricity;
    /**
     * 电压-单位V（开始连接/开始充电/结束充电 必填）
     */
    private BigDecimal voltage;
    /**
     * 充电任务Id(需要统计充电信息的情况必填)
     */
    private String chargerTaskId;

}
