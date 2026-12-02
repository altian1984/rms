package com.dao.sso.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-05-29 11:25
 */
@Data
public class UserSite {

    /**
     * 主键
     */
    @Id
    private String id;

    /**
     * 用户id
     */
    private String userId;

    /**
     * 区域id
     */
    private Integer siteId;

    /**
     * 收藏
     */
    private boolean isCollect = false;
}
