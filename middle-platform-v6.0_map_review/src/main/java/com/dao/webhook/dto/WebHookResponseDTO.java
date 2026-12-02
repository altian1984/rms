package com.dao.webhook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebHookResponseDTO {
    /**
     * 地址
     */
    private String url;

    /**
     * 队列
     */
    private String topic;

    /**
     * 返回结果code
     */
    private String statusCode;

    /**
     * 返回信息
     */
    private String message;
}
