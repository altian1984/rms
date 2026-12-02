package com.dao.entity.resource;

import com.dao.common.SortType;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@Document(collection = "DaoResourceGroup")
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoResourceGroupBackUp", def = "{'mapId':1,'id':-1}")
        })
@Component("ResourceGroup")
public class ResourceGroup extends BaseEntity {
    //主键ID
    @Id
    private String id;

    private Integer siteId;
    //组的类型
    private String groupType;
    //组名
    private String groupName;
    //描述
    private String desc;
    //资源组的唯一code
    private String code;
    //组内成员Id
    private List<String> members;
    //priority,distance,random
    private SortType sortType;

    //RandomAttempt: '随机尝试',
    //RandomValue: '随机一值',
    private RandomSort randomSortWay;

    private Map<String,Object> additional;

    //是否是系统创建的组
    private boolean isSystem = false;
}
