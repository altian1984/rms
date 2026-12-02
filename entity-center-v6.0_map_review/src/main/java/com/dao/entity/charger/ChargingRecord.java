package com.dao.entity.charger;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

/**
 * 充电适配器记录的充电记录
 *
 * @author Wallen
 * @date 2023/2/15 15:40
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoChargingRecord")
public class ChargingRecord {
    @Id
    private String id;
    /**
     * 充电桩硬件ID
     */
    private String chargerId;
    /**
     * 充电任务Id
     */
    private String chargerTaskId;
    /**
     * 进入对接状态时间(充电桩上报对接中)
     */
    private LocalDateTime connectingTime;
    /**
     * 对接完成时间(充电桩上报对接完成)
     */
    private LocalDateTime connectedTime;
    /**
     * 开始充电时间(充电桩上报开始充电)
     */
    private LocalDateTime startChargingTime;
    /**
     * 有充电电流时间（默认电流大于1A为开始放电）
     */
    private LocalDateTime actualChargingTime;
    /**
     * 实际充电结束时间（充电中变为可用）
     */
    private LocalDateTime actualChargingEndTime;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
