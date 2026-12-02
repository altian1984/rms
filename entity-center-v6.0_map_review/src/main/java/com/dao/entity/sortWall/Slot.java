package com.dao.entity.sortWall;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * @author Mireille
 * @date 2025 09
 */
@Data
@NoArgsConstructor
public class Slot {

    private String id;

    private int rowIndex;   // 行索引 (0-based)
    private int colIndex;   // 列索引 (0-based)

    private int capacity;   // 容量
    private SlotStatus status; // 状态
    private boolean indicatorLight; // 灯是否亮
    private boolean isDisabled = false; // 是否禁用

//    private Point3D position;     // 三维位置
    private Dimension3D dimension; // 单格尺寸

    private List<Item> items = new ArrayList<>(); // 放置的商品
}