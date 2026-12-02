package com.dao.webhook.controller;

import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.webhook.entity.MessageType;
import com.dao.webhook.entity.RegisterMessage;
import com.dao.webhook.service.RegisterTopicService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * 注册topic和webHook绑定
 */
@RestController
@RequestMapping("/dao/registerTopic")
@Slf4j
public class RegisterTopicController {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private RegisterTopicService registerTopicService;

    /**
     * 保存topic和webhook的注册关系
     * @param registerMessage
     * @return
     */
//    @PostMapping(value = "/saveRegisterTopic", produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity saveRegisterTopic(@RequestBody RegisterMessage registerMessage){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        registerMessage.setSiteId(siteId);
//        RegisterMessage result = registerTopicService.saveRegisterTopic(registerMessage);
//        return new ResponseEntity(result, HttpStatus.OK);
//    }

    /**
     * 解绑topic绑定
     * @param unboundRegisterDTOS
     * @return
     */
//    @PostMapping(value = "/UnboundRegisterTopic", produces = MediaType.APPLICATION_JSON_VALUE)
//    public ResponseEntity UnboundRegisterTopic(@RequestBody List<UnboundRegisterDTO> unboundRegisterDTOS){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        for(UnboundRegisterDTO unboundRegisterDTO : unboundRegisterDTOS){
//            unboundRegisterDTO.setSiteId(siteId);
//        }
//        registerTopicService.UnboundRegisterTopic(unboundRegisterDTOS);
//        return new ResponseEntity(ResultCode.SUCCESS, HttpStatus.OK);
//    }

    /**
     * 根据topic查绑定的消息
     * @param topic
     * @return
     */
    @GetMapping(value = "/getRegisterMessageByTopic", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getRegisterMessageByTopic(@RequestParam String topic){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        RegisterMessage registerMessageByTopic = registerTopicService.getRegisterMessageByTopic(siteId, topic);
        return new ResponseEntity(registerMessageByTopic, HttpStatus.OK);
    }

    /**
     * 获取所有的绑定关系
     * @return
     */
    @GetMapping(value = "/getAllRegisterMessage", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllRegisterMessage(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<MessageType, List<Object>> allRegisterMessage = registerTopicService.getAllRegisterMessage(siteId);
        return new ResponseEntity(allRegisterMessage, HttpStatus.OK);
    }

    /**
     * 根据siteId获取所有的绑定关系
     * @return
     */
    @GetMapping(value = "/getAllBindingMessageBySiteId", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<RegisterMessage>> getAllBindingMessageBySiteId(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<RegisterMessage> allBindingMessageBySiteId = registerTopicService.getAllBindingMessageBySiteId(siteId);
        return new ResponseEntity(allBindingMessageBySiteId, HttpStatus.OK);
    }

}
