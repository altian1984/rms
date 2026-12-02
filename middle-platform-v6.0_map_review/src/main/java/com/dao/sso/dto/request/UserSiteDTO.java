package com.dao.sso.dto.request;

import lombok.Data;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-06 11:23
 */
@Data
public class UserSiteDTO {

    private String userId;
    private List<Integer> sites;
    private boolean isCollect = false;
}
