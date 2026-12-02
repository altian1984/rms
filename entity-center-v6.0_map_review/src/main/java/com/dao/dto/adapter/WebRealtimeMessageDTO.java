package com.dao.dto.adapter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 推送给前端的实时消息
 *
 * @author wallen
 * @date 2023/3/21 16:39
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebRealtimeMessageDTO {
    /**
     * 时间戳
     */
    private String timeStamp;
    /**
     * 消息头
     */
    private String messageHead;
    /**
     * 消息体
     */
    private String message;

    public String toString() {
        return "[" + timeStamp + "]" + messageHead + ":[" + message + "]";
    }
}
