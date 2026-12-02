package com.dao.sysaction.dto;

import lombok.Data;

@Data
public class UnboundRegisterDTO {
    private Integer siteId;

    private String topic;

    /**
     * 绑定注册的ID
     */
    private String registerId;

    /**
     * 配置的传输方式的id
     */
    private String configId;
}
