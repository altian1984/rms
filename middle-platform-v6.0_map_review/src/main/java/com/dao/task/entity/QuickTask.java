package com.dao.task.entity;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Document(collection = "DaoQuickTask")
@Data
@CompoundIndexes(
        {
                @CompoundIndex(name = "quickTaskSearchIndexs", def = "{siteId : 1, updateTime : 1}")
        })
@Component("QuickTask")
public class QuickTask extends BaseEntity {
    @Id
    private String id;
    private Integer siteId;
    //任务名称
    private String name;
    //描述
    private String desc;
    //所属组的id
    private String groupId;
    //关联的自定义任务code
    private String taskCode;
    //任务变量
    private Map<String,Object> variable;
    //配置
    private Map<String,Object> config;
    //是否分享
    private Boolean isShared = false ;
    //分享的用户 空数组表示分享全部人员，有值分享到人
    private List<String> sharedUsers;
    //是否需要确定操作
    private Boolean isNeedConfirm = false;
    //快捷任务类型 自己创建的||别人共享的
    //前端展示
    @Transient
    private QuickTaskType quickTaskType;
    @Transient
    private Boolean isFavorite = false;
    //收藏该快捷任务的 用户
    private List<String> favoriteUsers;

}
