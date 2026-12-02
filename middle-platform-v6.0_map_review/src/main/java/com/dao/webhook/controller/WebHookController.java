package com.dao.webhook.controller;

import com.dao.common.log.RMSLogService;
import com.dao.interceptor.PassToken;
import com.dao.util.Util;
import com.dao.webhook.dto.TestWebHooKDTO;
import com.dao.webhook.dto.WebHookTopicDTO;
import com.dao.webhook.service.WebHookPushService;
import com.dao.common.BaseResult;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.webhook.entity.WebHook;
import com.dao.webhook.service.WebHookService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;

/**
 * 配置webHook接口
 */
@Slf4j
@RestController
@RequestMapping("/dao/webHook")
public class WebHookController {
    @Autowired
    private WebHookService webHookService;

    @Autowired
    private WebHookPushService webHookPushService;

    private RMSLogService rmsLogService;
    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }
    /**
     * 保存/修改webHook
     * @param webHook
     */
    @RequestMapping(value = "/saveWebHook", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<WebHook> saveWebHook(@RequestBody WebHook webHook){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        webHook.setSiteId(siteId);
        WebHook result = webHookService.saveWebHook(webHook);
        return new ResponseEntity(result, HttpStatus.OK);
    }

    /**
     * 根据id查询
     * @param id
     * @return
     */
    @RequestMapping(value = "/getWebHookById", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<WebHook> getWebHookById(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        WebHook webHookById = webHookService.getWebHookById(id);
        return new ResponseEntity(webHookById, HttpStatus.OK);
    }

    /**
     * 根据id删除
     * @param ids
     * @return
     */
    @RequestMapping(value = "/deleteWebHookById", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteWebHookById(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            webHookService.deleteAllByIds(ids,siteId);
            return new ResponseEntity(ids, HttpStatus.OK);
        }catch (Exception e){
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取所有Hook
     * @return
     */
    @RequestMapping(value = "/getAllWebHook", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<WebHook>> getAllWebHook(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<WebHook> allWebHook = webHookService.getAllWebHook(siteId);
        return new ResponseEntity(allWebHook, HttpStatus.OK);
    }

    /**
     * 获取所有 需要配置的mq消息名称
     * @return
     */
    @RequestMapping(value = "/getAllQueue", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<WebHookTopicDTO>> getAllQueue(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<WebHookTopicDTO> allQueue = webHookService.getAllQueue();
        return new ResponseEntity(allQueue, HttpStatus.OK);
    }

    /**
     * webhook示例测试
     * @param testWebHooKDTO
     * @return
     */
    @RequestMapping(value = "/testWebHook", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> testWebHook(@RequestBody TestWebHooKDTO testWebHooKDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        try {
            String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
            List<String> webHookResponseDTOS = webHookService.testWebHook(siteId, testWebHooKDTO);
            if (CollectionUtils.isNotEmpty(webHookResponseDTOS)){
                return new ResponseEntity(webHookResponseDTOS, HttpStatus.OK);
            }else {
                BaseResult result = new BaseResult();
                result.setCode("0");
                result.setMessage("ok");
                return new ResponseEntity(Arrays.asList(result.toString()), HttpStatus.OK);
            }
        }catch(Exception e){
            rmsLogService.error(siteId, "推送WebHook失败:[{}]", Util.getExceptionInfo(e));
            throw e;
        }
    }

    @PassToken
    @RequestMapping(value = "/testVehicleInfoChange", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<BaseResult> testWebHook1(HttpServletRequest httpServletRequest,@RequestBody Object webHookMessage){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        //HttpHeaders headers = httpEntity.getHeaders();
        String serverName = httpServletRequest.getServerName();
        String method = httpServletRequest.getMethod();
        //WebHookMessage body = httpEntity.getBody();
        System.out.println(serverName);
        System.out.println(method);
        System.out.println(webHookMessage);
        BaseResult baseResult = new BaseResult();
        baseResult.setCode("0");
        baseResult.setMessage("成功");
        rmsLogService.debug(siteId, "接收WebHook推送:[{}]", Util.GSON.toJson(webHookMessage));
        return new ResponseEntity(baseResult, HttpStatus.OK);
    }
    @RequestMapping(value = "/test", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity test(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        webHookPushService.judgeVehicleInfoIsChangedAndPush(siteId);
        return null;
    }
}
