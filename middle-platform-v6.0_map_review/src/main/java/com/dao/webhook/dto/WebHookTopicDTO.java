package com.dao.webhook.dto;

import com.dao.common.topic.WebHookTopic;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebHookTopicDTO {
    /**
     * topic名字
     */
    private String name;

    /**
     * topic描述
     */
    private String desc;

    /**
     * topic
     */
    private String webHookTopic;

    private String payload;

    private String response;

    private Boolean useResult = false;
}
