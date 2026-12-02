package com.dao.webhook.eventhanlder;


import com.dao.memory.GlobalMemory;
import com.dao.message.MessagePub;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.webhook.entity.BindRelation;
import com.dao.webhook.entity.MessageType;
import com.dao.webhook.entity.RegisterMessage;
import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.webhook.entity.WebHookMessage;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

@Slf4j
@Component
public class RMSEventBus {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    ApplicationContext applicationContext;

    @Autowired
    MessagePub messagePub;

    /**
     * 处理topic事件
     * @param siteId
     * @param topic
     * @param webHookMessage
     */
    public void pubEvent(Integer siteId, String topic, WebHookMessage webHookMessage, String taskId, String vehicleCode, String vehicleType, String vehicleModel){
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        //rmsLogService.debug(siteId,"事件推送前端消息，topic[{}],消息体[{}]", topic,message);
        if(webHookMessage == null){
            return;
        }
        String message = Util.GSON.toJson(webHookMessage);
        messagePub.sendString(message,topic);
        RegisterMessage registerMessage = siteMemory.getRegisterMessageByTopic(topic);
        if(registerMessage != null){
            String registerTopic = registerMessage.getTopic();
            if(topic.equals(registerTopic)){
                List<BindRelation> mappingRelation = registerMessage.getMappingRelation();
                if (CollectionUtils.isNotEmpty(mappingRelation)){
                    for(BindRelation abstractMessage : mappingRelation){
                        MessageType type = abstractMessage.getType();
                        AbstractEventHandler abstractEventHandler = this.getEventByType(type.toString());
                        if(abstractEventHandler != null){
                            try {

                                GlobalMemory.vertx.executeBlocking(f->{
                                    abstractEventHandler.eventHandler(siteId, topic, Util.GSON.toJson(webHookMessage.getData()), abstractMessage, taskId, vehicleCode, vehicleType, vehicleModel);
                                },false);
                            }catch (Exception e) {
                                rmsLogService.error(siteId, "事件消息发送失败[{}]", Util.getExceptionInfo(e));
                            }
                        }
                    }
                }
            }
        }else{
            Collection<AbstractEventHandler> eventHandlers = this.getAllEvent();
            try {
                if (eventHandlers != null) {
                    for (AbstractEventHandler event : eventHandlers) {
                        //通知地图变化
                        event.eventHandler(siteId,topic,message,null, taskId, vehicleCode, vehicleType, vehicleModel);
                    }
                }
            }catch (Exception e) {
                rmsLogService.error(siteId, "事件消息发送失败[{}]", Util.getExceptionInfo(e));
            }
        }
    }

    private AbstractEventHandler getEventByType(String type){
        if (StringUtils.isEmpty(type)){
            return null;
        }
        return (AbstractEventHandler) applicationContext.getBean(type);
    }

    private Collection<AbstractEventHandler> getAllEvent(){
        Collection<AbstractEventHandler> eventHandlers = SpringUtil.getBeansOfType(AbstractEventHandler.class);
//        if (abstractMapServices != null) {
//            for (AbstractMapService abstractMapService : abstractMapServices) {
//                //通知地图变化
//                abstractMapService.noticeMapChanged(siteId);
//            }
//        }
        return eventHandlers;
    }
}
