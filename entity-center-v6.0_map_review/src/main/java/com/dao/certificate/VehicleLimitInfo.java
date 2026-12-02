package com.dao.certificate;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleLimitInfo extends BaseEntity {


    /**
     * 车型
     */
    private String vehicleType;

    /**
     * 数量限制
     */
    private Integer vehicleLimit;

}
