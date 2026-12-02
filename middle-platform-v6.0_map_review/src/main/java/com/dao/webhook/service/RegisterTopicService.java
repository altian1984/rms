package com.dao.webhook.service;

import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.webhook.entity.AbstractMessage;
import com.dao.webhook.entity.MessageType;
import com.dao.webhook.entity.RegisterMessage;
import com.dao.webhook.entity.WebHook;
import com.dao.webhook.repository.RegisterWebHookRepository;
import com.dao.webhook.repository.WebHookRepository;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.*;

@Component
@Slf4j
public class RegisterTopicService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private RegisterWebHookRepository registerWebHookRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ApplicationContext context;

    @Autowired
    private WebHookRepository webHookRepository;

    /**
     * 保存注册的topic
     * @param registerMessage
     * @return
     */
//    public RegisterMessage saveRegisterTopic(RegisterMessage registerMessage){
//        String topic = registerMessage.getTopic();
//        Integer siteId = registerMessage.getSiteId();
//
//        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//        siteMemory.saveRegisterTopic(topic, registerMessage);
//        RegisterMessage saveResult = registerWebHookRepository.save(registerMessage);
//        return saveResult;
//    }

    /**
     * 解除topic绑定关系
     * @param unboundRegisterDTOS
     * @return
     */
//    public void UnboundRegisterTopic(List<UnboundRegisterDTO> unboundRegisterDTOS) {
//        for (UnboundRegisterDTO unboundRegisterDTO : unboundRegisterDTOS){
//            String registerId = unboundRegisterDTO.getRegisterId();
//            Integer siteId = unboundRegisterDTO.getSiteId();
//            String topic = unboundRegisterDTO.getTopic();
//            String configId = unboundRegisterDTO.getConfigId();
//            CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//            RegisterMessage registerMessageByTopic = siteMemory.getRegisterMessageByTopic(topic);
//            if (registerMessageByTopic != null){
//                List<AbstractMessage> mappingRelation = registerMessageByTopic.getMappingRelation();
//                List<AbstractMessage> filterMessage = mappingRelation.stream().filter(abstractMessage -> configId.equals(abstractMessage.getId())).collect(Collectors.toList());
//                mappingRelation.removeAll(filterMessage);
//                if (CollectionUtils.isEmpty(mappingRelation)){
//                    siteMemory.deleteRegisterTopicByTopic(topic);
//                }
//            }
//
//            RegisterMessage registerMessage = registerWebHookRepository.findOneById(registerId);
//            List<AbstractMessage> mappingRelation = registerMessage.getMappingRelation();
//            List<AbstractMessage> filterMessage = mappingRelation.stream().filter(abstractMessage -> configId.equals(abstractMessage.getId())).collect(Collectors.toList());
//            mappingRelation.removeAll(filterMessage);
//            if (CollectionUtils.isEmpty(mappingRelation)){
//                registerWebHookRepository.deleteById(registerId);
//            }else {
//                registerWebHookRepository.save(registerMessage);
//            }
//
//        }
//    }

    /**
     * 获取注册信息
     * @param siteId
     * @param topic
     * @return
     */
    public RegisterMessage getRegisterMessageByTopic(Integer siteId,String topic) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        RegisterMessage registerMessageByTopic = siteMemory.getRegisterMessageByTopic(topic);
        if (registerMessageByTopic == null){
            List<RegisterMessage> allByTopic = registerWebHookRepository.getAllByTopic(topic);
            registerMessageByTopic = allByTopic.get(0);
        }
        return registerMessageByTopic;
    }

    /**
     * 查询所有的绑定关系
     * @param siteId
     */
    public Map<MessageType, List<Object>> getAllRegisterMessage(Integer siteId) {
        Map<String, AbstractMessage> extendMessageTypeMap = context.getBeansOfType(AbstractMessage.class);
        Map<MessageType, List<Object>> allRegisterMap = new HashMap<>();
        if (extendMessageTypeMap != null){
            List<AbstractMessage> abstractMessageList = new ArrayList<>(extendMessageTypeMap.values());
            if (CollectionUtils.isNotEmpty(abstractMessageList)){
                for (AbstractMessage abstractMessage : abstractMessageList){
                    Class<? extends AbstractMessage> aClass = abstractMessage.getClass();
                    String className = aClass.getName();
                    if (!StringUtils.isEmpty(className)){
                        List<String> nameSplit = Arrays.asList(className.split("\\."));
                        String extendClassName = nameSplit.get(nameSplit.size() - 1);
                        if (MessageType.WebHookEvent.toString().equals(extendClassName)){
                            List<WebHook> webHookList = webHookRepository.findAllBySiteId(siteId);
                            List<Object> allWebHook = new ArrayList<>();
                            allWebHook.addAll(webHookList);
                            allRegisterMap.put(MessageType.WebHookEvent, allWebHook);
                        }
                    }
                }
            }
        }
        return allRegisterMap;
    }

    public List<RegisterMessage> getAllBindingMessageBySiteId(Integer siteId) {
        return registerWebHookRepository.getAllBySiteId(siteId);
    }
}
