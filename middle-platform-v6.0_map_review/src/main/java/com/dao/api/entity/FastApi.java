package com.dao.api.entity;

import com.dao.common.BaseResult;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("DaoFastApi")
@Component("FastApi")
public class FastApi extends BaseEntity {
    @Id
    private String id;

    private Integer siteId;
    /**
     * 快捷接口名称
     */
    private String name;
    /**
     * 描述
     */
    private String description;

    /**
     * 自定义接口的id
     */
    private String apiId;

    /**
     * 是否需要确定操作
     */
    private Boolean isNeedConfirm = false;

    /**
     * 是否分享
     */
    private Boolean isShared = false;

    /**
     * 分享用户，空值分享所有人，有值分享到人
     * 保存的userId
     */
    private List<String> sharedUsers;

    /**
     * 是否喜欢的
     */
    private Boolean isFavorite = false;

    /**
     * 收藏该快捷任务的 用户
     */
    private List<String> favoriteUsers;

    /**
     * 保存配置，
     */
    private Map<String,Map<String,Object>> config;

}
