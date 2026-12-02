package com.dao.task;

import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.dto.CustomTaskDTO;
import com.dao.task.dto.QuickTaskQuantityDTO;
import com.dao.task.entity.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class QuickTaskService {

    private RMSLogService rmsLogService;

    @Autowired
    private void inLogService(RMSLogService rmsLogService){
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private QuickTaskRepository quickTaskRepository;

    @Autowired
    private QuickTaskGroupRepository quickTaskGroupRepository;
    
    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 保存快捷任务
     * @param quickTask
     * @return
     */
    public String saveQuickTask(QuickTask quickTask){
        if(quickTask == null) return null;
        return quickTaskRepository.save(quickTask).getId();
    }

    /**
     * 添加收藏快捷任务
     * @param ids
     * @param userName
     */
    public void addFavoriteQuickTask(List<String> ids,String userName){
        if(CollectionUtils.isEmpty(ids) || StringUtils.isEmpty(userName)) return;
        ids.forEach(id->{
            QuickTask quickTask = quickTaskRepository.findById(id).orElse(null);
            if(quickTask!=null){
                List<String> list;
                if(CollectionUtils.isEmpty(quickTask.getFavoriteUsers())){
                    list = new ArrayList<>();
                    list.add(userName);
                }else{
                    list = quickTask.getFavoriteUsers();
                    if(!list.contains(userName)){
                        list.add(userName);
                    }
                }
                quickTask.setFavoriteUsers(list);
            }
            quickTaskRepository.save(quickTask);
        });
    }

    /**
     * 取消收藏快捷任务
     * @param ids
     * @param userName
     */
    public void deleteFavoriteQuickTask(List<String> ids,String userName){
        if(CollectionUtils.isEmpty(ids) || StringUtils.isEmpty(userName)) return;
        ids.forEach(id->{
            QuickTask quickTask = quickTaskRepository.findById(id).orElse(null);
            if(quickTask!=null){
                if(!CollectionUtils.isEmpty(quickTask.getFavoriteUsers())){
                    List<String> list = quickTask.getFavoriteUsers();
                    list.remove(userName);
                    quickTaskRepository.save(quickTask);
                }
            }
        });
    }

    /**
     * 获取用户可见快捷任务（当前用户创建 或者 共享过的快捷任务）
     * @param userName
     * @param siteId
     * @return
     */
    public Map<QuickTaskType,List<QuickTask>> getUserQuickTasks(String userName, String userId, Integer siteId){
        List<QuickTask> quickTasks = quickTaskRepository.findAllBySiteId(siteId);
        Map<QuickTaskType,List<QuickTask>> result = new HashMap<>();
        List<QuickTask> ownList = new ArrayList<>();
        List<QuickTask> sharedList = new ArrayList<>();
        List<QuickTask> favoriteList = new ArrayList<>();
        if(CollectionUtils.isEmpty(quickTasks)){
            return result;
        }
        //根据修改时间排序
        quickTasks.sort(Comparator.comparing(QuickTask::getUpdateTime).reversed());
        //所有快捷任务 用于管理员查看
        List<QuickTask> allList = new ArrayList<>(quickTasks);
        //用户收藏的快捷任务
        favoriteList = quickTasks.stream().filter(item->!CollectionUtils.isEmpty(item.getFavoriteUsers()) && item.getFavoriteUsers().contains(userName)).collect(Collectors.toList());
        List<QuickTask> allQuickTasks = quickTasks.stream().filter(item->item.getIsShared() || userName.equals(item.getCreatedByUser())).collect(Collectors.toList());
        if(!CollectionUtils.isEmpty(allQuickTasks)){
            List<QuickTask> finalFavoriteList = favoriteList;
            allQuickTasks.forEach(item->{
                if(!CollectionUtils.isEmpty(finalFavoriteList) && finalFavoriteList.contains(item)){
                    item.setIsFavorite(true);
                }
                if(userName.equals(item.getCreatedByUser())){
                    ownList.add(item);
                }
                if(item.getIsShared() &&(CollectionUtils.isEmpty(item.getSharedUsers()) || item.getSharedUsers().contains(userId))){
                    sharedList.add(item);
                }
            });
        }
        result.put(QuickTaskType.OWN,ownList);
        result.put(QuickTaskType.SHARED,sharedList);
        result.put(QuickTaskType.ALL,allList);
        result.put(QuickTaskType.FAVORITE,favoriteList);
        return result;
    }

    /**
     * 根据id获取快捷任务
     * @param id
     * @return
     */
    public QuickTask getQuickTaskById(String id){
        if(id == null) return null;
        Optional<QuickTask> quickTask =quickTaskRepository.findById(id);
        return quickTask.orElse(null);
    }

    /**
     * 根据组id获取快捷任务
     * @return
     */
    public List<QuickTask> getQuickTaskByGroupId(String groupId,Integer siteId){
        if(groupId == null) return new ArrayList<>();
        List<QuickTask> quickTasks;
        quickTasks = quickTaskRepository.findAllBySiteIdAndGroupId(siteId,groupId);
        if(CollectionUtils.isEmpty(quickTasks)){
            quickTasks = new ArrayList<>();
        }
        return quickTasks;
    }

    /**
     * 批量删除快捷任务
     * @param ids
     */
    public void deleteQuickTask(List<String> ids){
        if(CollectionUtils.isEmpty(ids)) return;
        quickTaskRepository.deleteAllByIdIn(ids);
    }

    /**
     * 保存快捷任务组
     * @param quickTaskGroup
     * @return
     */
    public String saveQuickTaskGroup(QuickTaskGroup quickTaskGroup){
        if(quickTaskGroup == null) return null;
        return quickTaskGroupRepository.save(quickTaskGroup).getId();
    }

    /**
     * 获取快捷任务组
     * @param siteId
     * @return
     */
    public List<QuickTaskGroup> getQuickTaskGroups(Integer siteId){
        List<QuickTaskGroup> quickTasks;
        quickTasks = quickTaskGroupRepository.findAllBySiteId(siteId);
        if(CollectionUtils.isEmpty(quickTasks)){
            quickTasks = new ArrayList<>();
        }
        return quickTasks;
    }

    /**
     * 批量删除 快捷任务组
     * @param ids
     */
    public void deleteQuickTaskGroup(List<String> ids){
        if(CollectionUtils.isEmpty(ids)) return;
        quickTaskGroupRepository.deleteAllByIdIn(ids);
    }

    /**
     * 封装快捷任务生成可以发自定义任务的格式
     * @param quickTaskId
     * @param siteId
     * @return
     */
    public CustomTaskDTO setQuickCustomTaskDTO(String quickTaskId,  Integer siteId){
        CustomTaskDTO customTaskDTO = new CustomTaskDTO();
        if(quickTaskId != null){
            QuickTask quickTask = quickTaskRepository.findById(quickTaskId).orElse(null);
            if (quickTask != null){
                try {
                    Map<String,Object> quickTaskVariable = quickTask.getVariable();
                    customTaskDTO.setCode(quickTask.getTaskCode());
                    customTaskDTO.setSiteId(siteId);
                    customTaskDTO.setParams(quickTaskVariable);
                }catch(Exception e){
                    rmsLogService.debug(siteId, "到点触发任务系统动作失败，原因[{}]", e.getMessage());
                }
            }
        }
        return customTaskDTO;
    }

    /**
     * 查询快捷任务的执行和等待数量
     * @param quickTaskId
     * @param siteId
     * @return
     */
    public QuickTaskQuantityDTO countQuickTaskNumById(String quickTaskId, Integer siteId) {
        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        QuickTaskQuantityDTO quickTaskQuantityDTO = new QuickTaskQuantityDTO();
        List<VehicleTask> allPipelineTaskList = siteMemory.getAllPipelineTaskList();
        List<VehicleTask> pipelineQuickTaskList = allPipelineTaskList.stream()
                .filter(vehicleTask -> vehicleTask.getCreateLink() != null && vehicleTask.getCreateLink().contains(quickTaskId)).collect(Collectors.toList());
        quickTaskQuantityDTO.setPipelineTasks(pipelineQuickTaskList.size());
        List<VehicleTask> allExecuteTaskList = siteMemory.getAllExecuteTaskList();
        List<VehicleTask> executeVehicleTasks = allExecuteTaskList.stream()
                .filter(vehicleTask -> vehicleTask.getCreateLink() != null && vehicleTask.getCreateLink().contains(quickTaskId)).collect(Collectors.toList());
        quickTaskQuantityDTO.setExecuteTasks(executeVehicleTasks.size());
        return quickTaskQuantityDTO;
    }

    /**
     * 查询所有的快接任务的已下发数量
     * @param userName
     * @param siteId
     * @return
     */
    public Map<String, QuickTaskQuantityDTO> countAllQuickTask(String userName,String userId,Integer siteId) {
        Map<QuickTaskType, List<QuickTask>> userQuickTasks = this.getUserQuickTasks(userName,userId, siteId);
        Map<String, QuickTaskQuantityDTO> quickTaskQuantityDTOMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(userQuickTasks)){
            List<QuickTask> quickTaskList = new ArrayList<>();
            quickTaskList.addAll(userQuickTasks.get(QuickTaskType.OWN));
            quickTaskList.addAll(userQuickTasks.get(QuickTaskType.SHARED));
            if (!CollectionUtils.isEmpty(quickTaskList)){
                List<String> quickTaskIds = quickTaskList.stream().map(QuickTask::getId).collect(Collectors.toList());
                for (String quickTaskId : quickTaskIds){
                    QuickTaskQuantityDTO quickTaskQuantityDTO = this.countQuickTaskNumById(quickTaskId, siteId);
                    quickTaskQuantityDTOMap.put(quickTaskId, quickTaskQuantityDTO);
                }
            }
        }
        return quickTaskQuantityDTOMap;
    }
}
