package com.dao.charger.dto;

import com.dao.common.ChargerStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/22
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChargerExceptionDTO {

    private Integer siteId;

    private String chargerId;

    private Integer chargerType;

    private ChargerStatusEnum chargerStatus;

    private String vehicleCode;

    private String vehicleType;

    private String errorName;

    private Integer errorIndex;

    private Long timeStamp;

}
