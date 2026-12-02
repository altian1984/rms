package com.dao.sso.entity;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;

import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-04-01 17:53
 */
@Data
public class Site extends BaseEntity {

    @Id
    private String id;
    /**
     * 区域id
     */
    private Integer siteId;
    /**
     * 区域名称
     */
    private String siteName;

    /**
     * 车辆限制
     */
    private Integer virtualVehicleLimit;

    /**
     * 过期时间
     */
    private Long expireDate;

    /**
     * 是否可用
     */
    private Boolean disabled;

    /**
     * 备注
     */
    private String desc;

    /**
     * 场景
     */
    private List<String> systemScenes;

    @Transient
    private boolean isCollect = false;

    @Transient
    private Integer vehicleCount = 0;

    @Transient
    private Integer taskCount = 0;

}

