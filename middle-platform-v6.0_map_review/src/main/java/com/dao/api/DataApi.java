package com.dao.api;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.Map;

/**
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "dataApiSiteIndexs", def = "{siteId : 1, updateTime : -1 }")
        })
@Document(collection = "DaoDataApi")
@Component("DataApi")
public class DataApi extends BaseEntity implements Serializable  {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String name;

    private String method;

    private Map<String,Object> header;

    private String body;

    private Map<String,Object> comment;

    private String description;

    private String url;

    private String type;

    private Map<String,Map<String,Object>> replace;
}

