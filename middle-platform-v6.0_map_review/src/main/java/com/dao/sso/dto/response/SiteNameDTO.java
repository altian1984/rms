package com.dao.sso.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/07
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SiteNameDTO {

    private Integer siteId;

    private String siteName;
}
