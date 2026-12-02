package com.dao.sso.dto.request;

import lombok.Data;

/**
 * @author wangrifeng
 * @description:
 * @date 2020-05-15 15:34
 */
@Data
public class UpdateUserDefaultSiteReq {

    String token;
    Integer siteId;
    String scene;
}
