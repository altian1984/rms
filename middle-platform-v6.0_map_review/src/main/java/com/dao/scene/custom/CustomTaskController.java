package com.dao.scene.custom;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.dto.CustomTargetParamDTO;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.scene.custom.entity.*;
import com.dao.task.entity.VehicleTask;
import com.dao.translate.I18nService;
import com.dao.util.AssertUtils;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 自定义任务接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/custom-task")
public class CustomTaskController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private I18nService i18nService;


    /**
     * 获取自定义任务资源定义
     *
     */
    @GetMapping(value = "getCustomParamType", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CustomTargetParamDTO>> getCustomParamType() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<CustomTargetParamDTO> customParamType = customTaskService.getCustomParamType(siteId);
        return new ResponseEntity<>(customParamType,HttpStatus.OK);
    }

//    /**
//     *获取返回区域
//     * @return
//     */
//    @GetMapping(value = "/getBackZone")
//    public ResponseEntity getBackZone(@RequestParam String mapId){
//        Integer siteId = siteIdThreadLocalManager.getSiteId();
//        String scene = SiteIdThreadLocalManager.getScene();
//        AssertUtils.checkUserSiteAuth(siteId,scene);
//        List<CustomResponseDTO> backZone = latentCustomService.getBackZone(mapId, siteId);
//        return new ResponseEntity<>(backZone, HttpStatus.OK);
//    }


    /**
     *
     * 保存自定义任务
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/saveCustomTask", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CustomTask> saveCustomTask(@RequestBody CustomTask customTask) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        customTask.setSiteId(siteId);
        CustomTask vehicleCustomTask = customTaskService.saveCustomTask(customTask);
        return new ResponseEntity<>(vehicleCustomTask, HttpStatus.OK);
    }

    /**
     *
     * 保存自定义任务
     * @return
     * @throws Exception
     */
    @RequestMapping(value = "/saveCustomTasks", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Integer> saveCustomTasks(@RequestBody List<CustomTask> customTasks) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Integer count = 0;
        if (!CollectionUtils.isEmpty(customTasks)) {
            for (CustomTask customTask : customTasks) {
                if (null != customTask) {
                    customTask.setSiteId(siteId);
                    CustomTask vehicleCustomTask = customTaskService.saveCustomTask(customTask);
                    count++;
                }
            }
        }
        return new ResponseEntity<>(count, HttpStatus.OK);
    }

    /**
     * 运行自定义任务
     * 保存自定义任务
     * @return
     * @throws Exception
     */
    @PostMapping(value = "/runCustomTask")
    public ResponseEntity<VehicleTask> runCustomTask(@RequestBody CustomTaskDTO customTaskDTO) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        customTaskDTO.setSiteId(siteId);
        VehicleTask vehicleTask = customTaskService.runCustomTask(customTaskDTO);
        return new ResponseEntity<>(vehicleTask,HttpStatus.OK);
    }

    /**
     * 根据siteId查询自定义任务
     * @return
     */
    @RequestMapping(value = "/getAllCustomTaskBySiteId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<CustomTask>> getAllCustomTaskBySiteId(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<CustomTask> allBysiteId = customTaskService.getAllCustomTaskBySiteId(siteId);
        List<String> customCodes = allBysiteId.stream().map(CustomTask::getCode).collect(Collectors.toList());
        List<CustomTask> customTasks = new ArrayList<>(GlobalMemory.customTaskMap.values());
        for(CustomTask customTask : customTasks){
            if(!customCodes.contains(customTask.getCode())){
                customTask.setSiteId(siteId);
                allBysiteId.add(customTask);
            }
        }
        List<CustomTask> translations = new ArrayList<>();
        for(CustomTask customTask : allBysiteId){
            CustomTask cloneTask = Util.GSON.fromJson(Util.GSON.toJson(customTask),CustomTask.class);
            if(cloneTask.getLabel() != null && cloneTask.getLabel().startsWith("@@")){
                String translation = i18nService.getValueFromI18n(cloneTask.getLabel());
                cloneTask.setName(translation);
            }
            if(!CollectionUtils.isEmpty(cloneTask.getCustomActions())){
                for(CustomAction customAction : cloneTask.getCustomActions().values()){
                    if(customAction.getLabel() != null && customAction.getLabel().startsWith("@@")){
                        String translation = i18nService.getValueFromI18n(customAction.getLabel());
                        customAction.setName(translation);
                    }
                }
            }
            if(!CollectionUtils.isEmpty(cloneTask.getCustomPreActions())){
                for(CustomAction customAction : cloneTask.getCustomPreActions().values()){
                    if(customAction.getLabel() != null && customAction.getLabel().startsWith("@@")){
                        String translation = i18nService.getValueFromI18n(customAction.getLabel());
                        customAction.setName(translation);
                    }
                }
            }
            if(!CollectionUtils.isEmpty(cloneTask.getCustomWaits())){
                for(CustomWaitAction customAction : cloneTask.getCustomWaits().values()){
                    if(customAction.getLabel() != null && customAction.getLabel().startsWith("@@")){
                        String translation = i18nService.getValueFromI18n(customAction.getLabel());
                        customAction.setName(translation);
                    }
                }
            }
            if(!CollectionUtils.isEmpty(cloneTask.getCustomGlobalParam())){
                for(CustomGlobalParam customGlobalParam : cloneTask.getCustomGlobalParam()){
                    if(customGlobalParam.getLabel() != null && customGlobalParam.getLabel().startsWith("@@")){
                        String translation = i18nService.getValueFromI18n(customGlobalParam.getLabel());
                        customGlobalParam.setName(translation);
                    }
                }
            }
            if(cloneTask.getFlowInstance() != null && cloneTask.getFlowInstance().getNodes() != null){
                for(CustomNode customNode : cloneTask.getFlowInstance().getNodes()){
                    if(customNode.getData() != null && customNode.getData().getLabel() != null && customNode.getData().getLabel().startsWith("@@")){
                        String translation = i18nService.getValueFromI18n(customNode.getData().getLabel());
                        customNode.getData().setName(translation);
                    }
                }
            }
            translations.add(cloneTask);
        }
        return new ResponseEntity<>(translations, HttpStatus.OK);
    }

    /**
     * 根据id批量删除
     * @param ids
     * @return
     */
    @RequestMapping(value = "/deleteAllCustomTaskByIds", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteAllCustomTaskByIds(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        customTaskService.deleteAllCustomTaskByIds(ids, siteId);
        return new ResponseEntity<>(ids, HttpStatus.OK);
    }



    /**
     * 获取锁的资源
     * @return
     */
    @RequestMapping(value = "/getLockResource", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getLockResource(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String, Map<String, List<String>>> lockResource = customTaskService.getLockResource();
        return new ResponseEntity<>(lockResource, HttpStatus.OK);
    }

    /**
     * 根据siteId查询自定义任务
     * @return
     */
    @RequestMapping(value = "/getCustomTaskByTaskId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CustomTask> getCustomTaskByTaskId(String taskId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CustomTask customTask = customTaskService.getCustomTaskByTaskId(siteId,taskId);
        return new ResponseEntity<>(customTask, HttpStatus.OK);
    }

    /**
     * 根据siteId查询自定义任务
     * @return
     */
    @RequestMapping(value = "/getCustomTaskByCustomCode", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<CustomTask> getCustomTaskByCustomCode(String customCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        CustomTask customTask = customTaskService.getCustomTaskByCustomCode(siteId,customCode);
        return new ResponseEntity<>(customTask, HttpStatus.OK);
    }

    /**
     * 获取自定义任务子任务和前置任务是否连续执行参数
     * @return
     */
    @GetMapping(value = "/getActionExecuteType", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<ActionExecuteType, String>> getActionExecuteType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<ActionExecuteType, String> actionExecuteType = customTaskService.getActionExecuteType();
        return new ResponseEntity<>(actionExecuteType, HttpStatus.OK);
    }


    @GetMapping(value = "/getCustomActionItem", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<String>> getCustomActionItem(){
        Map<String,StepTaskHandler> stepTaskHandlerMap = SpringUtil.getApplicationContext().getBeansOfType(StepTaskHandler.class);
        List<String> actionItems = new ArrayList<>();
        actionItems.add("CUSTOM");
        for(String key:stepTaskHandlerMap.keySet()){
            if(!key.equals("abstractStepTaskHandler")){
                actionItems.add(key.replace(Constant.VEHICLE_STEP_TASK,""));
            }
        }
        return new ResponseEntity<>(actionItems, HttpStatus.OK);
    }

}
