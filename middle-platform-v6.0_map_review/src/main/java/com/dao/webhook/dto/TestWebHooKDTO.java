package com.dao.webhook.dto;

import com.dao.webhook.entity.MappingRelation;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TestWebHooKDTO {

    /**
     * base url
     */
    private String url;

    //推送 header参数
    private Map<String,String> headers;

    /**
     * 地址和topic对应关系
     */
    private MappingRelation urlMappingRelation;

    /**
     * wenHook示例
     */
    private WebHookTopicDTO webHookTopicDTO;
}
