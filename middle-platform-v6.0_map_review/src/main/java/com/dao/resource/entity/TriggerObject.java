package com.dao.resource.entity;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

@Data
@Document(value = "DaoTriggerObject")
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoTriggerObjectIndexs", def = "{ updateTime : 1}")
        })
@Component("TriggerObject")
public class TriggerObject extends BaseEntity {
    @Id
    private String id;

    private String name;

    private String jsData; // 自定义触发器js代码

    private Map<String, ParamStruct> jsParams = new NullSafeConcurrentMap<>(); //自定义触发器替换参数

}
