package com.dao.webhook.dto;

import com.dao.common.ChargerStatusEnum;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChargeStatePushDTO {
    /**
     * 充电桩状态
     */
    private ChargerStatusEnum chargerStatusEnum;

    /**
     * 充电桩Id
     */
    private Integer chargerId;
}
