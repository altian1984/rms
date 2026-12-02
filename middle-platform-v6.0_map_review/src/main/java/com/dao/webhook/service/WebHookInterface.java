package com.dao.webhook.service;

import com.dao.webhook.dto.WebHookTopicDTO;

import java.util.List;

public interface WebHookInterface {

    List<WebHookTopicDTO> getQueues();
}
