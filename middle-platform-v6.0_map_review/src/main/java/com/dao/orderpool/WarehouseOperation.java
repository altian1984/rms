package com.dao.orderpool;

import lombok.Getter;

/**
 * 仓储操作类型枚举
 * 包含入库、出库、移库三种常见仓储操作
 */
public enum WarehouseOperation {
    /**
     * 入库操作：货物进入仓库
     */
    STOCK_IN("STOCK_IN", "STOCK_IN"),

    /**
     * 出库操作：货物离开仓库
     */
    STOCK_OUT("STOCK_OUT", "STOCK_OUT"),

    /**
     * 移库操作：货物在不同仓库或库位之间转移
     */
    STOCK_TRANSFER("STOCK_TRANSFER", "STOCK_TRANSFER");

    // 操作名称
    @Getter
    private final String name;
    // 操作描述
    @Getter
    private final String description;

    /**
     * 构造函数
     * @param name 操作名称
     * @param description 操作描述
     */
    WarehouseOperation(String name, String description) {
        this.name = name;
        this.description = description;
    }

    /**
     * 根据名称获取枚举值
     * @param name 操作名称
     * @return 对应的枚举值，如果没有找到则返回null
     */
    public static WarehouseOperation fromName(String name) {
        for (WarehouseOperation operation : values()) {
            if (operation.name.equals(name)) {
                return operation;
            }
        }
        return null;
    }
}

