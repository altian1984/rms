package com.dao.common.highavailable;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "DaoServerChange")
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "haServerChangeIndex", def = "{ createTime : 1 }")
        })
public class HaServerChange extends BaseEntity {

    @Id
    private String id;

    private String serverName;

    private String currentUrl;

    private boolean lockSuccess = false;

    protected Long lockTime = System.currentTimeMillis();
}
