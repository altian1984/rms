package com.dao.task.entity;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "DaoQuickTaskGroup")
@Data
@CompoundIndexes(
        {
                @CompoundIndex(name = "quickTaskGroupSearchIndexs", def = "{siteId : 1, updateTime : 1}")
        })
public class QuickTaskGroup extends BaseEntity {
    @Id
    private String id;
    //任务名称
    private String name;
    //描述
    private String desc;

    private Integer siteId;
}
