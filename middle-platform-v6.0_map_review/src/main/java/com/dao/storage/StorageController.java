package com.dao.storage;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageModel;
import com.dao.entity.storage.StorageType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.tasklog.LogLevel;
import com.dao.tasklog.LogType;
import com.dao.tasklog.TaskLogConstant;
import com.dao.tasklog.TaskLogService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.AssertUtils;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 储位管理接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/storage")
public class StorageController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StorageService storageService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private TaskLogService taskLogService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 新增储位
     * @param storage
     * @return
     */
    @RequestMapping(value = "/saveStorage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> saveLoad(@RequestBody Storage storage){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        AssertUtils.checkMandatoryFailed(storage.getStorageType(),"storageType");
        try {
            storage.setSiteId(siteId);
            List<Storage> result = storageService.saveStorages(siteId, Collections.singletonList(storage));
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 新增储位
     * @param storages
     * @return
     */
    @RequestMapping(value = "/saveStorages", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> saveLoad(@RequestBody List<Storage> storages){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Storage> results = new ArrayList<>();
            if(!CollectionUtils.isEmpty(storages)){
                List<StorageModel> storageModels = storages.stream().filter(storage -> storage.getModel() != null && storage.getModel().getCode() != null).map(Storage::getModel).collect(Collectors.toList());
                if(!CollectionUtils.isEmpty(storageModels)){
                    storageService.saveStorageModels(storageModels);
                }
                results = storageService.saveStorages(siteId,storages);
            }
            return new ResponseEntity(results,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有储位
     * @return
     */
    @RequestMapping(value = "/getStorage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> getStorage(@RequestBody StorageSearchParam searchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        searchParam.setSiteId(siteId);
        try {
            PageResponseData<Storage> result = storageService.getStorage(searchParam);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有储位
     * @return
     */
    @RequestMapping(value = "/getAllStorage", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> getAllStorage(@RequestParam(required = false) List<String> storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Storage> result;
            if(CollectionUtils.isEmpty(storageType)){
                result =  storageService.findAllStorageBySiteId(siteId);
            }else{
                result = storageService.findAllStorageBySiteIdAndStorageTypes(siteId,storageType);
            }
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取料箱储位列布局
     * @return
     */
    @RequestMapping(value = "/getAllStorageColumn", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StorageColumnDTO> getAllStorageColumn(@RequestParam(required = false) String storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<StorageColumnDTO> result = storageService.findAllStorageColumnBySiteId(siteId, storageType);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取料箱储位列布局
     * @return
     */
    @RequestMapping(value = "/getStorageByCode", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<Storage>> getStorageByCode(@RequestBody StorageFindDTO storageFindDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<Storage> storages = commonSiteMemory.getStorageMap().values().stream().filter(storage -> (storageFindDTO.getStorageType() == null || storageFindDTO.getStorageType().equals(storage.getStorageType()))
                    && (storageFindDTO.getStorageCode() == null || storageFindDTO.getStorageCode().equals(storage.getCode()))
                    && (storageFindDTO.getScanCode() == null || storageFindDTO.getScanCode().equals(storage.getScanCode()))
                    && (storageFindDTO.getInterActiveCode() == null || storageFindDTO.getInterActiveCode().equals(storage.getInterActiveCode()))).collect(Collectors.toList());
            return new ResponseEntity<>(storages,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取料箱储位列的储位列表
     * @return
     */
    @RequestMapping(value = "/getStoragesByColumn", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> getStorageColumnById(@RequestBody StorageModifyDTO storageModifyDTO){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Storage> result = storageService.findStorageByColumn(siteId, storageModifyDTO);
            return new ResponseEntity(result,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 获取所有料箱储位列布局
     * @return
     */
    @RequestMapping(value = "/getAllStoragesByType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Storage> getAllStoragesByType(@RequestParam String storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<Storage> result = storageService.getAllStoragesByType(siteId, storageType);
        return new ResponseEntity(result,HttpStatus.OK);
    }

    /**
     * 删除储位
     * @return
     */
    @RequestMapping(value = "/deleteStorage", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorage(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            storageService.deleteStorage(ids,siteId);
            return new ResponseEntity(ids,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 按site删除
     * @return
     */
    @RequestMapping(value = "/deleteStorageBySiteId", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorageBySiteId(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            storageService.deleteStorageBySiteId(siteId);
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }


    /**
     * 获取所有储位类型及翻译
     * @return
     */
    @RequestMapping(value = "/getAllStorageType", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity getAllStorageType(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            List<StorageType> storageTypes = new ArrayList<>();
            for(StorageType item : commonSiteMemory.getAllStorageType().values()){
                if(item != null){
                    StorageType storageType = Util.GSON.fromJson(Util.GSON.toJson(item),StorageType.class);
                    String name = null;
                    if(storageType.getKey() != null){
                        name = i18nService.getValueFromI18n(storageType.getKey());
                    }else{
                        name = storageType.getName();
                    }
                    if(name == null){
                        name = storageType.getCode();
                    }
                    storageType.setName(name);
                    String desc = null;
                    if(storageType.getDescTranslation() != null){
                        desc = i18nService.getValueFromI18n(storageType.getDescTranslation());
                    }else{
                        desc = storageType.getDesc();
                    }
                    storageType.setDesc(desc);
                    storageTypes.add(storageType);
                }
            }
            return new ResponseEntity(storageTypes,HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存储位类型
     * @param storageType
     * @return
     */
    @RequestMapping(value = "/saveStorageType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StorageType> saveStorageType(@RequestBody StorageType storageType){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        storageType.setSiteId(siteId);
        StorageType result = storageService.saveStorageType(storageType);
        return new ResponseEntity<>(result,HttpStatus.OK);
    }

    /**
     * 删除储位类型
     * @return
     */
    @RequestMapping(value = "/deleteStorageType", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorageType(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            if(!CollectionUtils.isEmpty(ids)){
                for(String id : ids){
                    try {
                        if(!StringUtils.isEmpty(id)){
                            StorageType storageType = storageService.getStorageTypeById(id);
                            if(storageType != null){
                                storageService.deleteStorageType(storageType);
                            }
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"删除储位类型[{}]失败:{}",id,Util.getExceptionInfo(e));
                    }
                }
            }
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存储位模型
     * @param storageModel
     * @return
     */
    @RequestMapping(value = "/saveStorageModel", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveStorageModel(@RequestBody StorageModel storageModel){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        storageService.saveStorageModel(storageModel,siteId);
        return new ResponseEntity(HttpStatus.OK);
    }


    /**
     * 获取所有储位模型
     * @return
     */
    @RequestMapping(value = "/getAllStorageModel", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<StorageModel> getAllStorageModel(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            return new ResponseEntity(storageService.findAllStorage(),HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 删除储位模型
     * @return
     */
    @RequestMapping(value = "/deleteStorageModel", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteStorageModel(@RequestBody List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            if(!CollectionUtils.isEmpty(ids)){
                for(String id : ids){
                    storageService.deleteStorageModel(id);
                }
            }
            return new ResponseEntity(HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 根据储位的code获取有哪些载具
     * @param landWayCode
     * @param locationId
     * @return
     */
    @RequestMapping(value = "/getAllLoadsByStorage", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<List<StorageLoadInfo>> getAllLoadsByStorage(@RequestParam String landWayCode, @RequestParam String locationId, @RequestParam String storageAngle){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<StorageLoadInfo> allLoadsByStorage = storageService.getAllLoadsByStorage(landWayCode, locationId, siteId, storageAngle);
        return new ResponseEntity<>(allLoadsByStorage, HttpStatus.OK);
    }

    /**
     * 根据点位列表新增储位
     *
     * @param locationIds
     * @return
     */
    @RequestMapping(value = "/generateStorages", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Integer> generateStorages(@RequestBody List<Integer> locationIds){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            List<Storage> results = new ArrayList<>();
            if(!CollectionUtils.isEmpty(locationIds)){
                for(Integer locationId : locationIds){
                    Storage storage = new Storage();
                    String id = Util.createId(siteId,ParamType.GROUND.toString(),locationId);
                    storage.setId(id);
                    storage.setDisabled(false);
                    storage.setGroundClearance(0);
                    storage.setCode(String.valueOf(locationId));
                    storage.setLocationId(String.valueOf(locationId));
                    storage.setSiteId(siteId);
                    storage.setStorageType(ParamType.GROUND.toString());
                    results.add(storage);
                }
                results = storageService.saveStorages(siteId,results);
            }
            return new ResponseEntity(results.size(),HttpStatus.OK);
        } catch (Exception e){
            rmsLogService.apiError(siteId, e, Util.getExceptionInfo(e));
            throw new RMSException(ResultCode.FAILED.getCode(), e.getMessage());
        }
    }

    /**
     * 保存储位的排号
     *
     * @param storageModifyDTOs
     * @return
     */
    @RequestMapping(value = "/saveToteRowCode", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Integer> saveToteRowCode(@RequestBody List<StorageModifyDTO> storageModifyDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        int count = 0;
        if (null != storageModifyDTOs && !CollectionUtils.isEmpty(storageModifyDTOs)) {
            List<Storage> result = storageService.findAllStorageBySiteId(siteId);
            if (!CollectionUtils.isEmpty(result)) {
                List<Storage> needSaveStorages = new ArrayList<>();
                for (Storage storage : result) {
                    for (StorageModifyDTO storageModifyDTO : storageModifyDTOs) {
                        if (null != storage
                                && null != storage.getLandWayCode() && storage.getLandWayCode().equals(storageModifyDTO.getLandWayCode())
                                && null != storage.getLocationId() && storage.getLocationId().equals(storageModifyDTO.getLocationId())
                                && null != storage.getStorageAngle() && storage.getStorageAngle().equals(storageModifyDTO.getStorageAngle())){
                            storage.setTunnelCode(storageModifyDTO.getTunnelCode());
                            needSaveStorages.add(storage);
                        }
                    }
                }
                result = storageService.saveStorages(siteId,needSaveStorages);
                count = result.size();
            }
        }
        return new ResponseEntity<>(count, HttpStatus.OK);
    }

    /**
     * 按照货架列号删除储位
     *
     * @param storageModifyDTOs
     * @return
     */
    @RequestMapping(value = "/removeStorageByColumn", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Integer> removeStorageByColumn(@RequestBody List<StorageModifyDTO> storageModifyDTOs){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);

        int count = 0;
        if (null != storageModifyDTOs && !CollectionUtils.isEmpty(storageModifyDTOs)) {
            List<Storage> result = storageService.findAllStorageBySiteId(siteId);
            if (!CollectionUtils.isEmpty(result)) {
                List<String> storageIds = new ArrayList<>();
                for (Storage storage : result) {
                    for (StorageModifyDTO storageModifyDTO : storageModifyDTOs) {
                        if (null != storage
                                && null != storage.getLandWayCode() && storage.getLandWayCode().equals(storageModifyDTO.getLandWayCode())
                                && null != storage.getLocationId() && storage.getLocationId().equals(storageModifyDTO.getLocationId())
                                && null != storage.getStorageAngle() && storage.getStorageAngle().equals(storageModifyDTO.getStorageAngle())){
                            storageIds.add(storage.getId());
                        }
                    }
                }
                if (!CollectionUtils.isEmpty(storageIds)) {
                    storageService.deleteStorage(storageIds,siteId);
                    count = storageIds.size();
                }
            }
        }
        return new ResponseEntity<>(count, HttpStatus.OK);
    }
}
