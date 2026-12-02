package com.dao.entity.device;

import lombok.Data;
import java.util.List;
import java.util.Map;

/**
 * 设备模型 (Thing Model) 定义
 */
@Data
public class DeviceModel {

    // 状态列表 (对应 Read)
    private List<Attribute> attributes;

    // 动作列表 (对应 Write)
    private List<Action> actions;

    // 事件列表 (对应 Event)
    private List<Event> events;

    /**
     * 属性/状态 (Read)
     */
    @Data
    public static class Attribute {
        private String name;         // 示例：当前所在楼层
        private String identifier;   // 示例：current_floor
        private String dataType;     // 示例：Int16, Boolean, String
        private boolean locked;      // 右侧锁图标状态
    }

    /**
     * 动作 (Write)
     */
    @Data
    public static class Action {
        private String name;         // 示例：设置目标楼层
        private String identifier;   // 示例：set_target_floor
        private boolean locked;
    }

    /**
     * 事件 (Event)
     */
    @Data
    public static class Event {
        private String name;         // 示例：已经申请到电梯
        private String identifier;   // 示例：evt_acquired
        private String outputData;   // 示例：{"success": true, "floor": 1}，建议用String存储JSON
        private boolean locked;
    }
}