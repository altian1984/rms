package com.dao.external.V1.dto;

import com.dao.entity.common.BaseEntity;
import lombok.Data;

@Data
public class SorterGoodsParamDTO extends BaseEntity {
    /**
     * 货物编码
     */
    private String goodsCode;

    /**
     * 投递口
     */
    private String deliveryPort;

    /**
     * 货物长
     */
    private String length;

    /**
     * 货物宽
     */
    private String width;

    /**
     * 货物高
     */
    private String high;

    /**
     * 滚筒类型
     */
    private RollerType rollerType;
}
