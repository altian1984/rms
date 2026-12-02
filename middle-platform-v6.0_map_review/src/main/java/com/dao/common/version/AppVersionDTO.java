package com.dao.common.version;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/06/16
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class AppVersionDTO {

    private String appName;

    private String version;
}
