package com.dao.dto.base;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 错误模版
 * @author Jie.Tan
 * @date 2022/4/27 8:15 PM
 */
@Data
@NoArgsConstructor
public class ErrorDTO {

    String id; // 错误消息id
    String message; // 消息描述
    Integer type; // 错误类型，特殊错误可以根据这个来处理
    Integer level; // 错误等级
    String currentOrderId; // 正在执行的任务
    Map<String, String> detailInfo; // 详细信息

    public ErrorDTO(String id, String message) {
        this.id = id;
        this.message = message;
    }

    public ErrorDTO(String id, String message, Integer type) {
        this.id = id;
        this.message = message;
        this.type = type;
    }

    public ErrorDTO(String id, String message, Integer type, Map<String, String> detailInfo) {
        this.id = id;
        this.message = message;
        this.type = type;
        this.detailInfo = detailInfo;
    }
}
