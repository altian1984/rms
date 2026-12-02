package com.dao.certificate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 系统固件类
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class SystemFirmwareDTO {
    /**
     * 制造商
     */
    private String manufacturer;

    /**
     * 名称
     */
    private String name;

    /**
     * 描述
     */
    private String description;

    /**
     * 版本
     */
    private String version;

    /**
     * 发布日期
     */
    private String releaseDate;
}
