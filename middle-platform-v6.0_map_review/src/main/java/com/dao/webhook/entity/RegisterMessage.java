package com.dao.webhook.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoRegisterMessage")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoRegisterMessageIndex", def = "{'topic':1}")
        })
public class RegisterMessage {
    @Id
    private String id;

    private Integer siteId;

    private String name;

    private String desc;

    private String topic;
    /**
     * topic和webhook绑定关系
     */
    private List<BindRelation> mappingRelation;
}
