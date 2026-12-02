package com.dao.webhook.eventhanlder;


import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.webhook.entity.BindRelation;
import com.dao.webhook.entity.WebHook;
import com.dao.webhook.repository.WebHookRepository;
import com.dao.webhook.service.WebHookService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.List;

@Component("WebHookEvent")
public class WebHookEvent extends AbstractEventHandler{

    @Autowired
    private RabbitTemplate rabbitTemplate;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private WebHookRepository webHookRepository;

    @Autowired
    private WebHookService webHookService;

    public WebHookEvent(){

    }
    @Override
    public List<String> eventHandler(Integer siteId, String topic, String message, BindRelation webHookList, String taskId, String vehicleCode, String vehicleType, String vehicleModel) {
        if(StringUtils.isEmpty(topic) || webHookList == null) {
            return null;
        }

        if(siteId != null){
//            if(!CollectionUtils.isEmpty(webHookList)){
//                //根据siteId过滤当前mq routingKey关联需要推送的url
//                if(!CollectionUtils.isEmpty(webHookList)){
//                    webHookList.forEach(item->{
//                        //TODO
//                        webHookService.sendMQWebHookMessage(siteId,item,message,topic);
//                    });
//                }
//            }
            String webHookId = webHookList.getBindId();
            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            WebHook webHookById = siteMemory.getWebHookById(webHookId);
            if (webHookById == null){
                webHookById = webHookRepository.findAllById(webHookId);
            }
            return webHookService.sendWebHookMessage(siteId,webHookById,message,topic, taskId, vehicleCode, vehicleType, vehicleModel);
        }
        return null;
    }
}
