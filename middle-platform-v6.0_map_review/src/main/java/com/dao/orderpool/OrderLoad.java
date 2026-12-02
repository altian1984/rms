package com.dao.orderpool;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;

@Data
public class OrderLoad {
    /**
     * 载具编码
     */
    private String loadCode;

    /**
     * 载具类型
     */
    //载具类型 LOAD_TYPE_ToteLoadType-料箱载具 LOAD_TYPE_PalletLoadType-托盘载具 LOAD_TYPE_LatentJackingLoadType-潜伏顶升载具
    private String loadType;

    /**
     * 载具角度
     */
    private Integer loadAngle;

    /**
     * 载具移动类型 STOCK_TRANSFER-移库 STOCK_IN-入库 STOCK_OUT-出库
     */
    private WarehouseOperation warehouseOperation;

    @JsonIgnore
    private String orderId;
}
