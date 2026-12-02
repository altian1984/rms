package com.dao.sso.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 消息响应
 *
 * @author wangrifeng
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class I18NDTO {

    private String code;

    private String message;

    private Map<String, Map<String,String>> data;

    public void setCodeAndMessage(String code, String message) {
        this.code = code;
        this.message = message;
    }
}
