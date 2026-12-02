package com.dao.charger.dto;

import com.dao.dto.base.BaseDTO;
import com.dao.entity.charger.Charger;
import com.dao.matrixMap.entity.charger.MapCharger;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 可用充电桩
 *
 * @author：wallen
 * @date: 2022/5/17
 */
@Data
@NoArgsConstructor
public class ChargerAvailableDTO extends BaseDTO {
    /**
     * 真实充电桩
     */
    private Charger charger;
    /**
     * 地图充电桩
     */
    private MapCharger mapCharger;
    /**
     * 充电桩优先级和距离打分
     */
    private double score;
}
