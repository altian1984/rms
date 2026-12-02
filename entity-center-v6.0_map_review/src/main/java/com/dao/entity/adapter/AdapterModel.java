package com.dao.entity.adapter;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/3/31 5:59 PM
 */
@Data
@NoArgsConstructor
public class AdapterModel {
    String id; // id
    String type; // 类型
//    float confidence; // 置信度
//    float RSSI; // 信号强度
    Long lastOnlineTime; // 上次在线时间
    Long addedTime; // 加入时间
    String connectionType; // 连接方式

    public AdapterModel(String id, String type, String connectionType) {
        this.id = id;
        this.type = type;
        this.connectionType = connectionType;
    }
}
