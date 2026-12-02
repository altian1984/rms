package com.dao.action;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ActionModel;
import com.dao.entity.action.ActionTemplate;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collection;
import java.util.List;


@RestController
@Slf4j
@RequestMapping("/dao/vehicle")
public class ActionController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ActionService actionService;


    /**
     * 获取动作参数类型
     * @return
     */
    @GetMapping("/getActionParamType")
    public ResponseEntity getActionParamType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(actionService.getActionParamTypeByTranslation(),HttpStatus.OK);
    }

    /**
     * 获取动作类型
     * @return
     */
    @GetMapping("/getActionType")
    public ResponseEntity getActionType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(actionService.getActionTypeByTranslation(),HttpStatus.OK);
    }

    /**
     * 保存动作模型
     * @return
     */
    @PostMapping("/saveActionModel")
    public ResponseEntity saveActionModel(@RequestBody ActionModel model){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        actionService.addActionModel(siteId,model);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 保存动作模型
     * @return
     */
    @PostMapping("/batchSaveActionModel")
    public ResponseEntity batchSaveActionModel(@RequestBody List<ActionModel> model){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        actionService.batchAddActionModel(siteId,model);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 保存动作模型
     * @return
     */
    @PostMapping("/saveActionTemplate")
    public ResponseEntity saveActionTemplate(@RequestBody ActionTemplate actionTemplate){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        actionService.addActionTemplate(siteId,actionTemplate);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 查询默认小车动作
     *
     * @param adapterType
     * @return
     */
    @GetMapping("/getDefaultVehicleActions")
    public ResponseEntity<Collection<ActionModel>> getDefaultVehicleActions(String adapterType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(actionService.getDefaultVehicleActions(adapterType),HttpStatus.OK);
    }

}
