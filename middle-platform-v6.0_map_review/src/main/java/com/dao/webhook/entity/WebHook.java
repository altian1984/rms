package com.dao.webhook.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoWebHook")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoWebHookIndexs", def = "{'siteId':1}")
        })
@Component("webhook")
public class WebHook extends AbstractMessage {

    private String url;
    //private String token;
    /**
     * 超时时间 默认60s
     */
    private Integer timeOut = 60;

    /**
     * 重试次数，默认3次
     */
    private Integer tryCount = 3;

    //推送 header参数
    private Map<String,String> headers;

    private Integer siteId;

    private List<MappingRelation> urlMappingRelation;

}
