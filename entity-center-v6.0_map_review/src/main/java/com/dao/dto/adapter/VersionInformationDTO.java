package com.dao.dto.adapter;

import com.dao.dto.base.BaseDTO;
import lombok.Data;

/**
 * 版本信息
 *
 * @author wallen
 * @date 20210823
 */
@Data
public class VersionInformationDTO extends BaseDTO {
    /**
     * version: 2.4.5
     * git commit: 79c12e4
     * git branch: master
     * build time: 2021-08-23T11:11:45+0800
     */
    private String version;
    private String gitCommit;
    private String gitBranch;
    private String buildTime;

    private boolean isMainServer;
    private String ipAddress;
}
