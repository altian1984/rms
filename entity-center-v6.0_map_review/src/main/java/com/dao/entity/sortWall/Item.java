package com.dao.entity.sortWall;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * @author Mireille
 * @date 2025 09
 */
@Data
public class Item {

    private String skuId;
    private String name;
    private String orderId;
    private LocalDateTime timestamp;
}
