package com.dao.task;


import com.dao.entity.action.ParamType;
import com.dao.entity.load.LoadType;
import com.dao.entity.path.TaskStatus;
import com.dao.entity.storage.StorageType;
import com.dao.entity.vehicle.VehicleType;
import com.dao.common.annotation.LazyInjectOnce;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.memory.GlobalMemory;
import com.dao.scene.custom.CustomTaskService;
import com.dao.scene.custom.dto.CustomParamDTO;
import com.dao.scene.custom.dto.CustomTargetParamDTO;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.task.dto.TaskLimitStatusDTO;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTask;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.dao.vehicle.service.VehicleService;
import com.google.gson.reflect.TypeToken;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Component
@Slf4j
public class TaskLimiterService {
    @Autowired
    private TaskLimiterRepository taskLimiterRepository;


    @Autowired
    private I18nService i18nService;

    @Autowired
    private CustomTaskService customTaskService;

    @LazyInjectOnce
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @LazyInjectOnce
    private VehicleService vehicleService;

    /**
     * 限流器保存
     * @param siteId
     * @param taskLimiter
     */
    public TaskLimiter saveTaskLimit(Integer siteId, TaskLimiter taskLimiter) {
        //根据mapId和groupType删除已有限流器
        if(taskLimiter.getLimitType() != null && taskLimiter.getTaskLimitTime() != null && !CollectionUtils.isEmpty(taskLimiter.getResourceCodes())){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            TaskLimiter result = taskLimiterRepository.save(taskLimiter);
            commonSiteMemory.saveTaskLimit(result);
            return result;
        }
        return null;
    }

    /**
     * 获取限流器
     * @param siteId
     * @return
     */
    public List<TaskLimiter> getTaskLimitBySiteId(Integer siteId) {
        List<TaskLimiter> taskLimiters = taskLimiterRepository.findBySiteId(siteId);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        for (TaskLimiter taskLimiter : taskLimiters){
            if(!CollectionUtils.isEmpty(commonSiteMemory.getTaskLimit())
                    && commonSiteMemory.getTaskLimit().containsKey(taskLimiter.getTaskLimitTime())
                    && commonSiteMemory.getTaskLimit().get(taskLimiter.getTaskLimitTime()).containsKey(taskLimiter.getId())){
                TaskLimiter memoryLimiter = commonSiteMemory.getTaskLimit().get(taskLimiter.getTaskLimitTime()).get(taskLimiter.getId());
                if(memoryLimiter != null){
                    taskLimiter.setCurrentUse(memoryLimiter.getCurrentUse());
                }
            }
        }
        return taskLimiterRepository.findBySiteId(siteId);
    }



    /**
     * 根据Id批量删除限流
     * @param ids
     * @return
     */
    public void deleteTaskLimitById(Integer siteId,List<String> ids){
        if(!CollectionUtils.isEmpty(ids)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for(String id : ids){
                TaskLimiter taskLimiter = taskLimiterRepository.findById(id).orElse(null);
                if(taskLimiter != null){
                    commonSiteMemory.removeTaskLimit(taskLimiter);
                    taskLimiterRepository.deleteById(id);
                }
            }
        }
    }

    /**
     * 根据Id批量删除限流
     * @param taskLimitStatusDTO
     * @return
     */
    public void changeTaskLimitStatus(Integer siteId, TaskLimitStatusDTO taskLimitStatusDTO){
        List<String> ids = taskLimitStatusDTO.getIds();
        if(!CollectionUtils.isEmpty(ids)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for(String id : ids){
                Optional<TaskLimiter> limiter = taskLimiterRepository.findById(id);
                if(limiter.isPresent()){
                    TaskLimiter taskLimiter = limiter.get();
                    taskLimiter.setDisabled(taskLimitStatusDTO.isDisabled());
                    taskLimiterRepository.save(taskLimiter);
                    commonSiteMemory.saveTaskLimit(taskLimiter);
                }
            }
        }
    }

    public List<CustomTargetParamDTO> getTaskLimitResource(Integer siteId){
        List<CustomTargetParamDTO> customTargetParamDTOS = customTaskService.getCustomParamType(siteId);
        //自定义任务
        List<CustomTask> allBysiteId = customTaskService.getAllCustomTaskBySiteId(siteId);
        List<CustomTask> customTasks = new ArrayList<>(GlobalMemory.customTaskMap.values());
        for(CustomTask customTask : customTasks){
            customTask.setSiteId(siteId);
            allBysiteId.add(customTask);
        }
        List<CustomParamDTO> customTaskParams = new ArrayList<>();
        for(CustomTask customTask : allBysiteId){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(customTask.getCode());
            customParamDTO.setName(customTask.getName());
            customTaskParams.add(customParamDTO);
        }

        CustomTargetParamDTO customTargetParamDTO = new CustomTargetParamDTO();
        customTargetParamDTO.setKey(ParamType.TASK.toString());
        customTargetParamDTO.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_TASK));
        customTargetParamDTO.setCustomTaskDTOS(customTaskParams);
        customTargetParamDTOS.add(customTargetParamDTO);

        //小车类型
        List<CustomParamDTO> vehicleTypes = new ArrayList<>();
        Map<String,VehicleType> vehicleTypeMap = commonSiteMemoryManager.getAllVehicleType(siteId);
        for(VehicleType vehicleType : vehicleTypeMap.values()){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(vehicleType.getCode());
            String translate = vehicleService.getVehicleTypeTranslate(siteId,vehicleType.getCode());
            customParamDTO.setName(translate);
            vehicleTypes.add(customParamDTO);
        }

        CustomTargetParamDTO vehicleType = new CustomTargetParamDTO();
        vehicleType.setKey(ParamType.VEHICLE+"_"+ParamType.TYPE);
        vehicleType.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_VEHICLE_TYPE));
        vehicleType.setCustomTaskDTOS(vehicleTypes);
        customTargetParamDTOS.add(vehicleType);

        //载具类型
        List<CustomParamDTO> loadTypes = new ArrayList<>();
        Map<String, LoadType> loadTypeMap = SpringUtil.getApplicationContext().getBeansOfType(LoadType.class);

        for(LoadType loadType : loadTypeMap.values()){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(loadType.getCode());
            customParamDTO.setName(i18nService.getValueFromI18n(loadType.getName()));
            loadTypes.add(customParamDTO);
        }

        CustomTargetParamDTO loadType = new CustomTargetParamDTO();
        loadType.setKey(ParamType.LOAD+"_"+ParamType.TYPE);
        loadType.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_VEHICLE_TYPE));
        loadType.setCustomTaskDTOS(loadTypes);
        customTargetParamDTOS.add(loadType);

        //储位类型
        List<CustomParamDTO> storageTypes = new ArrayList<>();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String,StorageType> storageTypeMap = commonSiteMemory.getAllStorageType();

        for(StorageType storageType : storageTypeMap.values()){
            CustomParamDTO customParamDTO = new CustomParamDTO();
            customParamDTO.setCode(storageType.toString());
            customParamDTO.setName(i18nService.getValueFromI18n(storageType.getName()));
            storageTypes.add(customParamDTO);
        }

        CustomTargetParamDTO storageType = new CustomTargetParamDTO();
        storageType.setKey(ParamType.STORE+"_"+ParamType.TYPE);
        storageType.setLabel(i18nService.getValueFromI18n(MessageConstant.PLATFORM_CUSTOM_TASK_STORE_TYPE));
        storageType.setCustomTaskDTOS(storageTypes);
        customTargetParamDTOS.add(storageType);
        return customTargetParamDTOS;
    }

    public TaskLimiter taskIsLimit(List<TaskLimiter> taskLimits, String paramCode, String limitType, VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, boolean isSubmit){
        return taskIsLimit(taskLimits, paramCode, limitType, vehicleTask, commonSiteMemory, isSubmit,false);
    }

    public static void main(String[] args) {
        String taskLimitss ="{\n" +
                "    \"id\": \"685698a86d774d68a490de27\",\n" +
                "    \"siteId\": 19,\n" +
                "    \"name\": null,\n" +
                "    \"describe\": null,\n" +
                "    \"limitType\": \"CELL\",\n" +
                "    \"resourceCodes\": [\n" +
                "        \"A4\",\n" +
                "        \"A6\",\n" +
                "        \"A8\",\n" +
                "        \"A10\",\n" +
                "        \"A12\",\n" +
                "        \"A14\",\n" +
                "        \"A16\",\n" +
                "        \"A18\",\n" +
                "        \"A20\",\n" +
                "        \"A22\",\n" +
                "        \"A24\"\n" +
                "    ],\n" +
                "    \"resourceType\": null,\n" +
                "    \"limitNum\": 3,\n" +
                "    \"balanceNum\": 9,\n" +
                "    \"canPrepare\": true,\n" +
                "    \"taskLimitTime\": \"stepTaskStart\",\n" +
                "    \"disabled\": false,\n" +
                "    \"allLimit\": false,\n" +
                "    \"allBalance\": false,\n" +
                "    \"currentUse\": null,\n" +
                "    \"type\": null,\n" +
                "    \"limit\": true,\n" +
                "    \"balance\": false\n" +
                "}";
        String cc = "{\n" +
                "    \"685e336b2f7b803e58add533\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_84\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A8\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b22f7b803e58ae3afa\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_10\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A781\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339b2f7b803e58ae1bc8\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_75\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b72f7b803e58ae4136\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_25\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A758\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33752f7b803e58ade45c\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_42\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A10\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33952f7b803e58ae12a0\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_18\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A758\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33772f7b803e58ade618\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_32\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A8\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337c2f7b803e58aded85\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_11\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A781\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33672f7b803e58adcf07\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_71\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A14\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e338c2f7b803e58ae04c7\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_28\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A961\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b82f7b803e58ae427e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_78\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33892f7b803e58ae00f1\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_69\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A758\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33642f7b803e58adca53\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_88\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A6\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337e2f7b803e58adf0ad\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_65\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A14\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e335d2f7b803e58adc029\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_103\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A12\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33922f7b803e58ae0ddf\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_19\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A891\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c52f7b803e58ae548f\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_52\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33642f7b803e58adc9cf\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_80\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A6\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33ba2f7b803e58ae44a6\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_41\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A781\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33872f7b803e58adfe17\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_93\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33622f7b803e58adc7b4\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_43\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_BG5P\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A16\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33a52f7b803e58ae2871\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_33\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A781\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e338e2f7b803e58ae075e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_96\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A985\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33bc2f7b803e58ae48e4\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_3\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A681\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c22f7b803e58ae5167\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_26\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A681\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e333b2f7b803e58ad8e37\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_1\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A10\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33522f7b803e58adaeea\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_51\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_BG5P\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A16\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b42f7b803e58ae3d42\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_46\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A891\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e336e2f7b803e58add952\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_48\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c72f7b803e58ae57e5\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_20\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A781\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339e2f7b803e58ae1ef4\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_118\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A681\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339c2f7b803e58ae1c44\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_116\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A758\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33862f7b803e58adfc48\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_108\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A961\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b22f7b803e58ae3ad6\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_17\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A891\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b42f7b803e58ae3d59\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_101\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A691\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c22f7b803e58ae50ea\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_31\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A961\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33952f7b803e58ae128b\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_24\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33bf2f7b803e58ae4cba\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_22\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33bc2f7b803e58ae4813\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_121\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33872f7b803e58adfd99\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_68\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A985\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e336d2f7b803e58add798\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_94\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33782f7b803e58ade833\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_35\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A12\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33a32f7b803e58ae26f1\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_83\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A691\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33902f7b803e58ae0a29\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_102\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A691\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33842f7b803e58adf956\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_56\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A681\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33852f7b803e58adfb0e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_61\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33992f7b803e58ae176e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_53\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A781\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33812f7b803e58adf507\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_114\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33bb2f7b803e58ae45fc\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_44\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33782f7b803e58ade8a2\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_72\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A961\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339a2f7b803e58ae1932\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_112\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A681\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33a82f7b803e58ae2cfd\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_67\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A681\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33692f7b803e58add1aa\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_119\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A14\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33662f7b803e58adccdb\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_124\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A12\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33ae2f7b803e58ae34e9\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_104\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A758\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33842f7b803e58adf8de\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_113\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A891\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339f2f7b803e58ae219d\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_91\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A961\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e333e2f7b803e58ad9375\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_123\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A4\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337c2f7b803e58aded89\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_92\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A781\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33892f7b803e58ae0168\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_74\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A691\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33922f7b803e58ae0e58\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_100\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A881\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33e62f7b803e58ae8074\": {\n" +
                "        \"TASK\": [\n" +
                "            \"RUN_TO_REST\"\n" +
                "        ],\n" +
                "        \"REST\": [\n" +
                "            \"A800\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_87\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33732f7b803e58ade0ca\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_40\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A881\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b62f7b803e58ae3fad\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_122\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A681\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33ac2f7b803e58ae32f3\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_97\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A961\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b92f7b803e58ae43c1\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_59\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A781\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b42f7b803e58ae3d5e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_109\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A881\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33ba2f7b803e58ae451c\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_63\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A881\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33ae2f7b803e58ae35c6\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_50\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A985\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339e2f7b803e58ae2042\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_110\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A691\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e339d2f7b803e58ae1e0c\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_58\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A881\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e335c2f7b803e58adbedf\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_98\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A4\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33752f7b803e58ade382\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_8\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A14\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33622f7b803e58adc7c2\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_79\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A12\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33be2f7b803e58ae4ad6\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_37\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A985\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337f2f7b803e58adf2f7\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_125\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A8\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33bd2f7b803e58ae496b\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_27\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A891\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33752f7b803e58ade30d\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_2\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A681\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33a62f7b803e58ae2af3\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_55\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A891\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33982f7b803e58ae1669\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_30\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A758\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337a2f7b803e58adeacc\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_76\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A681\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337a2f7b803e58adeae5\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_23\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33aa2f7b803e58ae2fb9\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_66\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A985\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e336a2f7b803e58add373\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_13\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A8\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33672f7b803e58adcf92\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_90\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A691\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c82f7b803e58ae5983\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_107\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A781\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b12f7b803e58ae3878\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_39\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A781\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c02f7b803e58ae4e02\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_9\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A961\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e333d2f7b803e58ad90dc\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_86\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_BG5P\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A16\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e336f2f7b803e58addb1d\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_36\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A4\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c62f7b803e58ae5710\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_89\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A961\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33902f7b803e58ae0ba8\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_7\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A891\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33a32f7b803e58ae2613\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_105\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A881\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33852f7b803e58adfafc\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_4\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A6\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c92f7b803e58ae5a67\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_12\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A881\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e338b2f7b803e58ae0367\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_45\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A691\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e334d2f7b803e58ada809\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_99\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A4\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33802f7b803e58adf3cd\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_95\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A691\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33822f7b803e58adf64c\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_73\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A781\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337e2f7b803e58adf11b\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_81\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A781\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c92f7b803e58ae5a63\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_82\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A891\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33712f7b803e58addea3\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_117\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A6\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33932f7b803e58ae0f4b\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_CWJCvQMV\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_21\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_TVzq\",\n" +
                "            \"CELL_EQLe\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1194\",\n" +
                "            \"A1370\",\n" +
                "            \"A881\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33992f7b803e58ae1850\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_tZTt9tl7\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_34\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_RU4O\",\n" +
                "            \"CELL_BkaV\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_6Oc1\",\n" +
                "            \"CELL_SoUG\",\n" +
                "            \"CELL_z3CK\",\n" +
                "            \"CELL_OuzN\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1191\",\n" +
                "            \"A1372\",\n" +
                "            \"A985\",\n" +
                "            \"A529\",\n" +
                "            \"A1350\",\n" +
                "            \"A1351\",\n" +
                "            \"A481\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33712f7b803e58adddc5\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_6\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A10\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e337c2f7b803e58aded5e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_5\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_Yds7\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A10\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33c52f7b803e58ae5574\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_F3f5gVQ5\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_29\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_vG0x\",\n" +
                "            \"CELL_UAf8\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1200\",\n" +
                "            \"A1366\",\n" +
                "            \"A881\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33b82f7b803e58ae4202\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_lUzqBYhi\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_111\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_k19i\",\n" +
                "            \"CELL_uHZD\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_dOhy\",\n" +
                "            \"CELL_oH3z\",\n" +
                "            \"CELL_TkHf\",\n" +
                "            \"CELL_q5Q0\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1204\",\n" +
                "            \"A1364\",\n" +
                "            \"A781\",\n" +
                "            \"A289\",\n" +
                "            \"A1360\",\n" +
                "            \"A1361\",\n" +
                "            \"A241\"\n" +
                "        ]\n" +
                "    },\n" +
                "    \"685e33732f7b803e58ade13e\": {\n" +
                "        \"TASK\": [\n" +
                "            \"cst_rKu6trMb\"\n" +
                "        ],\n" +
                "        \"VEHICLE\": [\n" +
                "            \"S_19_simulated_small_sorter_57\"\n" +
                "        ],\n" +
                "        \"CELL_GROUP\": [\n" +
                "            \"CELL_KKt6\",\n" +
                "            \"CELL_aGPk\",\n" +
                "            \"CELL_ReCU\",\n" +
                "            \"CELL_besN\",\n" +
                "            \"CELL_nynA\",\n" +
                "            \"CELL_DeHQ\",\n" +
                "            \"CELL_sM7x\"\n" +
                "        ],\n" +
                "        \"VEHICLE_TYPE\": [\n" +
                "            \"simulated_small_sorter\"\n" +
                "        ],\n" +
                "        \"CELL\": [\n" +
                "            \"A1197\",\n" +
                "            \"A1368\",\n" +
                "            \"A691\",\n" +
                "            \"A409\",\n" +
                "            \"A1354\",\n" +
                "            \"A1355\",\n" +
                "            \"A361\"\n" +
                "        ]\n" +
                "    }\n" +
                "}";
        TaskLimiter taskLimit = Util.GSON.fromJson(taskLimitss,TaskLimiter.class);
        Map<String, Map<String,List<String>>> ccc = Util.GSON.fromJson(cc,new TypeToken<Map<String, Map<String,List<String>>>>(){}.getType());

        Map<String, Map<String, List<String>>> paramCount = new HashMap<>();
        for(String taskId : ccc.keySet()){
            Map<String,List<String>> pipelineParamsCount = ccc.get(taskId);
            if(!CollectionUtils.isEmpty(pipelineParamsCount)){
                for(Map.Entry<String,List<String>> entry : pipelineParamsCount.entrySet()){
                    String key = entry.getKey();
                    List<String> values = entry.getValue();
                    Map<String,List<String>> paramsCount = paramCount.get(key);
                    if(values != null){
                        if(paramsCount == null){
                            paramsCount = new HashMap<>();
                        }
                        for(String param : values){
                            List<String> c = paramsCount.get(param);
                            if(c == null){
                                c = new ArrayList<>();
                            }
                            if(!c.contains(taskId)){
                                c.add(taskId);
                                paramsCount.put(param,c);
                            }
                        }
                        paramCount.put(key,paramsCount);
                    }
                }
            }
        }

        String limitType = ParamType.CELL.toString();
        String paramCode = "A20";
        String taskId = "testTask";
        if(limitType != null && paramCode != null){
            Map<String,List<String>> typeCount = paramCount.get(limitType);
            if(typeCount == null){
                typeCount = new HashMap<>();
            }
            List<String> count = typeCount.get(paramCode);
            if(count == null){
                count = new ArrayList<>();
            }
            if(!count.contains(taskId)){
                count.add(taskId);
            }
            typeCount.put(paramCode,count);
            paramCount.put(limitType,typeCount);
        }
        List<String> codes = taskLimit.getResourceCodes();

        String resourceType = taskLimit.getResourceType();
        String type = taskLimit.getLimitType();
        boolean isLimit = taskLimit.isLimit();
        Integer limitNum = taskLimit.getLimitNum();
        Boolean allLimit = taskLimit.getAllLimit();
        boolean isBalance = taskLimit.isBalance();
        Integer balanceNum = taskLimit.getBalanceNum();
        Boolean allBalance = taskLimit.getAllBalance();
        if(allLimit == null){
            allLimit = true;
        }
        if(allBalance == null){
            allBalance = true;
        }
        Map<String,List<String>> counts = paramCount.get(type);
        //rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]check限流[{}]，当前限流次数[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(counts));
        if(counts != null){
            List<String> allLimitUse = new ArrayList<>();
            List<String> allBalanceUse = new ArrayList<>();
            for(String code : codes){
                String key = code;
                if(!type.contains(ParamType.GROUP.toString()) && !type.equals(ParamType.TASK.toString()) && resourceType != null){
                    key = Util.createId(19,resourceType,code);
                }
                List<String> count = counts.get(key);
                if(count != null){
                    if(isLimit){
                        if(allLimit){
                            allLimitUse.addAll(count);
                        }else{
                            if(limitNum != null && limitNum.intValue() < count.size()){
                                break;
                            }
                        }
                    }else if(isBalance && true){
                        if(allBalance){
                            allBalanceUse.addAll(count);
                        }else{
                            if(balanceNum != null && balanceNum.intValue() < count.size()){
                                break;
                            }
                        }
                    }

                }
            }
            if(isLimit && allLimit){
                if(limitNum != null && limitNum.intValue() < allLimitUse.size()){
                    System.out.println("limit");
                }
            }
            if(isBalance && allBalance){
                if(balanceNum != null && balanceNum.intValue() < allBalanceUse.size()){

                    System.out.println("balance");
                }
            }
        }
    }

    /**
     * 限流
     * @param taskLimits
     * @param paramCode
     * @param limitType
     * @param vehicleTask
     * @param commonSiteMemory
     * @param isSubmit
     * @return
     */
    public TaskLimiter taskIsLimit(List<TaskLimiter> taskLimits, String paramCode, String limitType, VehicleTask vehicleTask, CommonSiteMemory commonSiteMemory, boolean isSubmit, boolean needBalance){
        TaskLimiter taskLimiter = null;
        if(CollectionUtils.isEmpty(taskLimits)){
            return taskLimiter;
        }
        long time = System.currentTimeMillis();
        Map<String, Map<String,List<String>>> taskCount = new HashMap<>();
        if(isSubmit){
            CustomTask customTask = commonSiteMemory.getVehicleCustomTask(vehicleTask.getTaskId());
            Map<String,List<String>> currentTaskParamsCount = commonSiteMemory.recordTaskParamsCount(vehicleTask,customTask,false);
            taskCount.put(vehicleTask.getTaskId(),currentTaskParamsCount);
            taskCount.putAll(commonSiteMemory.getPipelineParamsCount());
        }
        taskCount.putAll(commonSiteMemory.getExecuteParamsCount());
        Map<String, Map<String, List<String>>> paramCount = new HashMap<>(totalCount(taskCount,commonSiteMemory));

        if(limitType != null && paramCode != null){
            Map<String,List<String>> typeCount = paramCount.get(limitType);
            if(typeCount == null){
                typeCount = new HashMap<>();
            }
            List<String> count = typeCount.get(paramCode);
            if(count == null){
                count = new ArrayList<>();
            }
            if(!count.contains(vehicleTask.getTaskId())){
                count.add(vehicleTask.getTaskId());
            }
            typeCount.put(paramCode,count);
            paramCount.put(limitType,typeCount);
        }


        for (TaskLimiter taskLimit : taskLimits) {
            List<String> codes = taskLimit.getResourceCodes();
            if(taskLimit.getDisabled() != null && taskLimit.getDisabled()){
                continue;
            }
            if(CollectionUtils.isEmpty(codes)){
                continue;
            }
            if(taskLimit.getLimitNum() == null){
                continue;
            }
            if(limitType != null && !limitType.equals(taskLimit.getLimitType())){
                continue;
            }
            String resourceType = taskLimit.getResourceType();
            String type = taskLimit.getLimitType();
            boolean isLimit = taskLimit.isLimit();
            Integer limitNum = taskLimit.getLimitNum();
            Boolean allLimit = taskLimit.getAllLimit();
            boolean isBalance = taskLimit.isBalance();
            Integer balanceNum = taskLimit.getBalanceNum();
            Boolean allBalance = taskLimit.getAllBalance();
            if(allLimit == null){
                allLimit = true;
            }
            if(allBalance == null){
                allBalance = true;
            }
            Map<String,List<String>> counts = paramCount.get(type);
            //rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]check限流[{}]，当前限流次数[{}]",vehicleTask.getTaskId(),Util.GSON.toJson(counts));
            if(counts != null){
                List<String> allLimitUse = new ArrayList<>();
                List<String> allBalanceUse = new ArrayList<>();
                boolean hasResource = false;
                for(String code : codes){
                    String key = code;
                    if(!type.contains(ParamType.GROUP.toString()) && !type.equals(ParamType.TASK.toString()) && resourceType != null){
                        key = Util.createId(commonSiteMemory.getSiteId(),resourceType,code);
                    }
                    if(key.equals(paramCode)){
                        hasResource = true;
                    }
                    List<String> count = counts.get(key);
                    if(count != null){
                        if(isLimit){
                            if(allLimit){
                                allLimitUse.addAll(count);
                            }else{
                                if(limitNum != null && limitNum.intValue() < count.size() && (paramCode == null || paramCode.equals(key))){
                                    taskLimiter = TaskLimiter.cloneTaskLimit(taskLimit);
                                    taskLimiter.setCurrentUse(count);
                                    taskLimiter.setType(Constant.LIMIT);
                                    taskLimiter.setLimitResource(key);
                                    break;
                                }
                            }
                        }else if(isBalance && needBalance){
                            if(allBalance){
                                allBalanceUse.addAll(count);
                            }else{
                                if(balanceNum != null && balanceNum.intValue() < count.size() && (paramCode == null || paramCode.equals(key))){
                                    taskLimiter = TaskLimiter.cloneTaskLimit(taskLimit);
                                    taskLimiter.setCurrentUse(count);
                                    taskLimiter.setType(Constant.BALANCE);
                                    taskLimiter.setLimitResource(key);
                                    break;
                                }
                            }
                        }

                    }
                }
                if(isLimit && allLimit && hasResource){
                    if(limitNum != null && limitNum.intValue() < allLimitUse.size()){
                        taskLimiter = TaskLimiter.cloneTaskLimit(taskLimit);
                        taskLimiter.setCurrentUse(allLimitUse);
                        taskLimiter.setType(Constant.LIMIT);
                        taskLimiter.setLimitResource(taskLimit.getId());
                        break;
                    }
                }
                if(isBalance && allBalance && needBalance && hasResource){
                    if(balanceNum != null && balanceNum.intValue() < allBalanceUse.size()){
                        taskLimiter = TaskLimiter.cloneTaskLimit(taskLimit);
                        taskLimiter.setCurrentUse(allBalanceUse);
                        taskLimiter.setType(Constant.BALANCE);
                        taskLimiter.setLimitResource(taskLimit.getId());
                        break;
                    }
                }
            }

        }
        //rmsLogService.debug(vehicleTask.getSiteId(),"任务[{}]校验限流cost[{}]",vehicleTask.getTaskId(),System.currentTimeMillis()-time);
        return taskLimiter;
    }

    public Map<String,Map<String,List<String>>> totalCount(Map<String,Map<String,List<String>>> counts,CommonSiteMemory commonSiteMemory){
        Map<String,Map<String,List<String>>> paramCount = new HashMap<>();
        for(String taskId : counts.keySet()){
            VehicleTask vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
            if(vehicleTask == null){
                vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
            }
            if(vehicleTask == null || TaskStatus.Wait.equals(vehicleTask.getTaskStatus())){
                continue;
            }
            Map<String,List<String>> pipelineParamsCount = counts.get(taskId);
            if(!CollectionUtils.isEmpty(pipelineParamsCount)){
                for(Map.Entry<String,List<String>> entry : pipelineParamsCount.entrySet()){
                    String key = entry.getKey();
                    List<String> values = entry.getValue();
                    Map<String,List<String>> paramsCount = paramCount.get(key);
                    if(values != null){
                        if(paramsCount == null){
                            paramsCount = new HashMap<>();
                        }
                        for(String param : values){
                            List<String> count = paramsCount.get(param);
                            if(count == null){
                                count = new ArrayList<>();
                            }
                            if(!count.contains(taskId)){
                                count.add(taskId);
                                paramsCount.put(param,count);
                            }
                        }
                        paramCount.put(key,paramsCount);
                    }
                }
            }
        }
        return paramCount;
    }

}
