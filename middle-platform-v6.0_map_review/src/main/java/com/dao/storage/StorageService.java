package com.dao.storage;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.lock.LockStoreCellValue;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.resource.ResourceGroup;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageModel;
import com.dao.entity.storage.StorageType;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadRepository;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.dto.ResourceGroupDTO;
import com.dao.resource.repository.ResourceGroupRepository;
import com.dao.resource.service.ResourceGroupService;
import com.dao.resource.service.StorageLockService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Slf4j
public class StorageService {


    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StorageRepository storageRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private MatrixMapService mapService;


    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private ResourceGroupService resourceGroupService;

    @Autowired
    private ResourceGroupRepository resourceGroupRepository;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private LoadRepository loadRepository;

    @Autowired
    private StorageModelRepository storageModelRepository;

    @Autowired
    private StorageInterfaceImpl storageInterfaceImpl;

    @Autowired
    private StorageLockService storageLockService;

    @Autowired
    private StorageTypeRepository storageTypeRepository;

    public StorageInterface storageInterface(String storageType){
        Map<String,StorageInterface> storageInterfaceMap = SpringUtil.getApplicationContext().getBeansOfType(StorageInterface.class);
        if(CollectionUtils.isEmpty(storageInterfaceMap)){
            throw new RMSException(ResultCode.FAILED.getCode(), "当前没有储位类型插件！");
        }
        StorageInterface storageInterface = null;
        try {
            if(storageType != null){
                storageInterface = SpringUtil.getBean(Constant.STORAGE_TYPE_SERVICE+storageType, StorageInterface.class);
            }else{
                storageInterface = storageInterfaceImpl;
            }
        }catch (Exception e){
            storageInterface = storageInterfaceImpl;
        }
        if(storageInterface == null){
            storageInterface = storageInterfaceImpl;
        }
        return storageInterface;
    }

    public StorageType saveStorageType(StorageType storageType){
        if(storageType == null || storageType.getCode() == null || storageType.getSiteId() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "storage type code or siteId is null");
        }
        String id = Util.createId(storageType.getSiteId(),storageType.getCode());
        storageType.setId(id);
        StorageType result = storageInterface(storageType.getCode()).saveStorageType(storageType);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(result.getSiteId());
        commonSiteMemory.getStorageTypeMap().put(result.getCode(),result);
        return result;
    }

    public void deleteStorageType(StorageType storageType){
        if(storageType == null){
            return;
        }
        storageInterface(storageType.getCode()).deleteStorageType(storageType);
        if(storageType.getSiteId() != null && storageType.getCode() != null){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(storageType.getSiteId());
            commonSiteMemory.getStorageTypeMap().remove(storageType.getCode());
        }
    }

    public StorageType getStorageTypeById(String id){
        return storageTypeRepository.findById(id).orElse(null);
    }


    public List<Storage> saveStorages(Integer siteId,List<Storage> storages) {

        List<Storage> results = new ArrayList<>();
        if(!CollectionUtils.isEmpty(storages) && siteId != null){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String,List<Storage>> needSaveStorage = new HashMap<>();

            for(Storage storage : storages){

                String storageType = storage.getStorageType();
                if(storageType == null){
                    //throw new RMSException(ResultCode.FAILED.getCode(), "platform.storage.add.failed.noStorageType");
                    continue;
                }
                if(StringUtils.isEmpty(storage.getCode())){
                    //throw new RMSException(ResultCode.FAILED.getCode(), "platform.storage.add.failed.noStorageCode");
                    continue;
                }
                if(storage.getLocationId() != null && storage.getAreaCode() == null){
                    Layout layout = mapService.getCachedActiveMapBySiteId(storage.getSiteId());
                    if(layout != null){
                        SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                        if(sysCell != null){
                            storage.setAreaCode(sysCell.getAreaCode());
                        }else{
                            //throw new RMSException(ResultCode.FAILED.getCode(), "platform.storage.add.failed.layoutNoStorageLocation");
                            continue;
                        }
                    }
                }
                if(storage.getId()!=null){
                    storage.setUpdateTime(LocalDateTime.now());
                }
                if(storage.getStorageModel() != null){
                    StorageModel storageModel = storageModelRepository.findByCode(storage.getStorageModel());
                    if(storageModel == null){
                        //throw new RMSException(ResultCode.FAILED.getCode(), "platform.storage.add.failed.noStorageModel",storage.getStorageModel());
                        continue;
                    }
                    storage.setModel(storageModel);
                }
                if(StringUtils.isEmpty(storage.getScanCode())){
                    storage.setScanCode(storage.getCode());
                }
                if(StringUtils.isEmpty(storage.getInterActiveCode())){
                    storage.setInterActiveCode(storage.getCode());
                }

                String interActiveId = Util.createId(storage.getSiteId(),storage.getStorageType(), storage.getInterActiveCode());
                Storage otherStorage = commonSiteMemory.getInterActiveStorageMap().get(interActiveId);
                if(otherStorage != null && !otherStorage.getId().equals(storage.getId())){
                    continue;
                }

                String id = Util.createId(storage.getSiteId(),storage.getStorageType(), storage.getCode());
                storage.setId(id);
                List<Storage> storageList = needSaveStorage.get(storageType);
                if(storageList == null){
                    storageList = new ArrayList<>();
                }
                storageList.add(storage);
                needSaveStorage.put(storageType,storageList);
            }


            if(!CollectionUtils.isEmpty(needSaveStorage)){
                for(Map.Entry<String,List<Storage>> entry : needSaveStorage.entrySet()){
                    List<Storage> saves = storageInterface(entry.getKey()).saveStorages(siteId,storages);
                    if(!CollectionUtils.isEmpty(saves)){
                        results.addAll(saves);
                    }
                }
            }

            if(!CollectionUtils.isEmpty(results)){
                for(Storage storage : results){
                    Storage oldStorage = commonSiteMemory.getStorageById(storage.getId());
                    if(oldStorage != null){
                        String oldInterActiveId = Util.createId(oldStorage.getSiteId(),oldStorage.getStorageType(), oldStorage.getInterActiveCode());
                        commonSiteMemory.getInterActiveStorageMap().remove(oldInterActiveId);
                    }
                    commonSiteMemory.saveStorage(storage);
                }
            }
        }



        return results;
    }


    /**
     * 获取储位 分页
     *
     * @param param
     * @return
     * @throws Exception
     */
    public PageResponseData<Storage> getStorage(StorageSearchParam param) throws Exception {
        Query query = param.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new Exception("页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        //查询出一共的条数
        Long total = mongoTemplate.count(query, Storage.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        //查询
        List<Storage> list = mongoTemplate.find(query.with(pageable), Storage.class);
        String languageTypes = UserThreadLocalManager.getUserLanguage();
        processLoadInfo(list,param.getSiteId(),languageTypes);
        PageResponseData<Storage> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }


    public List<Storage> processLoadInfo(List<Storage> list, Integer siteId,String languageTypes){
        if(!CollectionUtils.isEmpty(list)){
            list.forEach(item->{
                List<ResourceGroup> resourceGroups = resourceGroupService.getResourceGroupByCode(ParamType.STORE.toString(),item.getId(),siteId);
                List<String> groupNames = resourceGroups.stream().map(ResourceGroup::getGroupName).collect(Collectors.toList());
                item.setGroupNames(groupNames);
                String storageKey = MessageConstant.PLATFORM_RESOURCE_STORAGE + item.getStorageType().toString();
                String value = i18nService.getValueFromI18nByLanguage(storageKey,languageTypes);
                item.setStorageTypeName(value);
            });
        }
        return list;
    }
    /**
     * 批量删除载具
     * @param ids
     */
    public void deleteStorage(List<String> ids, Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<Storage> result =storageRepository.findAllByIdIn(ids);
        Map<String,List<String>> storageMap = new HashMap<>();
        List<ResourceGroup> allResource = resourceGroupRepository.findAllBySiteId(siteId);
        for(Storage storage : result){
            String storageId = storage.getId();
            if(storage.getStorageType() != null){
                List<String> deleteIds = storageMap.get(storage.getStorageType());
                if(deleteIds == null){
                    deleteIds = new ArrayList<>();
                }
                if(!deleteIds.contains(storageId)){
                    deleteIds.add(storageId);
                    storageMap.put(storage.getStorageType(),deleteIds);
                }

            }
            commonSiteMemory.removeStorage(storageId);
        }
        if(!CollectionUtils.isEmpty(storageMap)){
            for(Map.Entry<String,List<String>> entry : storageMap.entrySet()){
                storageInterface(entry.getKey()).deleteStorageById(siteId,entry.getValue());
            }
        }

        resourceGroupService.deleteGroupMembers(siteId,ids,ParamType.STORE.toString());
    }

    public void saveStorageModel(StorageModel storageModel,Integer siteId){
        if(storageModel.getCode() != null){
            storageModelRepository.save(storageModel);
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
            if(!CollectionUtils.isEmpty(storageMap.values())){
                List<Storage> matchStorages = storageMap.values().stream().filter(item->storageModel.getCode().equals(item.getStorageModel())).collect(Collectors.toList());
                if(!CollectionUtils.isEmpty(matchStorages)){
                    //matchStorages.forEach(commonSiteMemory::saveStorage);
                    for (Storage storage : matchStorages){
                        storage.setModel(storageModel);
                    }
                }
            }
        }
    }

    public void saveStorageModels(List<StorageModel> storageModels){
        storageModelRepository.saveAll(storageModels);
    }

    public List<StorageModel> findAllStorage(){
        return storageModelRepository.findAll();
    }

    public Storage findStorageById(String id){
        return storageRepository.findById(id).orElse(null);
    }

    public void deleteStorageModel(String id){
        Optional<StorageModel> temp = storageModelRepository.findById(id);
        if(temp.isPresent()){
            StorageModel storageModel = temp.get();
            if(storageModel.getCode() != null){
                List<Storage> storages = storageRepository.findByStorageModel(storageModel.getCode());
                if(CollectionUtils.isEmpty(storages)){
                    storageModelRepository.deleteById(id);
                }
            }
        }
    }

    public List<Storage> findAllStorageBySiteId(Integer siteId){
        List<Storage> storages = storageRepository.findAllBySiteId(siteId);
        Map<String,StorageModel> storageModelMap = new HashMap<>();
        if (!CollectionUtils.isEmpty(storages)) {
            for(Storage storage : storages){
                String storageModelCode = storage.getStorageModel();
                if(storageModelCode != null){
                    StorageModel storageModel = storageModelMap.get(storageModelCode);
                    if(storageModel == null){
                        storageModel = storageModelRepository.findByCode(storageModelCode);
                        if(storageModel != null){
                            storageModelMap.put(storageModelCode,storageModel);
                        }
                    }
                    if(storageModel != null){
                        storage.setModel(storageModel);
                    }
                }
            }
        }
        return storages;
    }

    public List<Storage> findAllStorageBySiteIdAndStorageType(Integer siteId,String storageType){
        List<Storage> storages = storageRepository.findAllBySiteIdAndStorageType(siteId,storageType);
        Map<String,StorageModel> storageModelMap = new HashMap<>();
        for(Storage storage : storages){
            String storageModelCode = storage.getStorageModel();
            if(storageModelCode != null){
                StorageModel storageModel = storageModelMap.get(storageModelCode);
                if(storageModel == null){
                    storageModel = storageModelRepository.findByCode(storageModelCode);
                    if(storageModel != null){
                        storageModelMap.put(storageModelCode,storageModel);
                    }
                }
                if(storageModel != null){
                    storage.setModel(storageModel);
                }
            }
        }
        return storages;
    }

    public List<Storage> findAllStorageBySiteIdAndStorageTypes(Integer siteId,List<String> storageTypes){
        List<Storage> storages = storageRepository.findAllBySiteIdAndStorageTypeIn(siteId,storageTypes);
        Map<String,StorageModel> storageModelMap = new HashMap<>();
        for(Storage storage : storages){
            String storageModelCode = storage.getStorageModel();
            if(storageModelCode != null){
                StorageModel storageModel = storageModelMap.get(storageModelCode);
                if(storageModel == null){
                    storageModel = storageModelRepository.findByCode(storageModelCode);
                    if(storageModel != null){
                        storageModelMap.put(storageModelCode,storageModel);
                    }
                }
                if(storageModel != null){
                    storage.setModel(storageModel);
                }
            }
        }
        return storages;
    }

    public List<StorageColumnDTO> findAllStorageColumnBySiteId(Integer siteId, String storageType){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
        List<StorageColumnDTO> storageColumnDTOList = new ArrayList<>();
        Layout layout = mapService.getCachedActiveMapBySiteId(siteId);
        if (null != storageMap && layout != null) {
            Map<String, StorageColumnDTO> storageColumnMap = new HashMap<>();
            Iterator<Map.Entry<String, Storage>> iterator = storageMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Storage> entry = iterator.next();
                Storage storage = entry.getValue();
                if (null == storage || null == storage.getLocationId()) {
                    continue;
                }
                SysCell sysCell = layout.getSysCellMap().get(storage.getLocationId());
                if(sysCell == null){
                    continue;
                }
                if (null != storageType && !storageType.isEmpty() && !storageType.equals(storage.getStorageType().toString())) {
                    continue;
                }
                String columnId = storage.getLandWayCode() + Constant.HYPHEN + storage.getLocationId() + Constant.HYPHEN + storage.getStorageAngle();
                if (!storageColumnMap.containsKey(columnId)) {
                    if (null == storage.getLandWayCode()) {
                        continue;
                    }
                    String templateId = null;
                    if(storage.getAdditionInfo() != null){
                        Object o = storage.getAdditionInfo().get("templateId");
                        if(o != null){
                            templateId = String.valueOf(o);
                        }
                    }
                    StorageColumnDTO storageColumnDTO = new StorageColumnDTO(storage.getLandWayCode(),
                            storage.getLocationId(), storage.getStorageModel(),storage.getDisabled(),
                            storage.getVehicleAngle(), storage.getStorageAngle(), storage.getOffsetX(), storage.getOffsetY(),templateId);
                    List<LockStoreCellValue> loadIdsInStorage = storageLockService.getLoadIdsInLocation(siteId,storageColumnDTO.getLId(), sysCell.getAreaCode());
                    storageColumnDTO.setUq(loadIdsInStorage.size());
                    storageColumnDTO.getSCodes().add(storage.getCode());
                    storageColumnDTO.setTq(1);
                    storageColumnDTO.setTCode(storage.getTunnelCode());
                    storageColumnDTO.setAdditional(storage.getAdditionInfo());
                    storageColumnDTOList.add(storageColumnDTO);
                    storageColumnMap.put(columnId, storageColumnDTO);
                }else{
                    StorageColumnDTO savedStorageColumn = storageColumnMap.get(columnId);
                    savedStorageColumn.setTq(savedStorageColumn.getTq() + 1);
                    String loadIdsInStorage = storageLockService.getLoadIdsInStorage(siteId,storage.getId(), savedStorageColumn.getLId(), sysCell.getAreaCode());
                    Integer useCount = 0;
                    if (loadIdsInStorage != null){
                        useCount = 1;
                    }
                    savedStorageColumn.setUq(savedStorageColumn.getUq() + useCount);
                    savedStorageColumn.getSCodes().add(storage.getCode());
                }
            }
        }
        return storageColumnDTOList;
    }

    public List<Storage> findStorageByColumn(Integer siteId, StorageModifyDTO storageModifyDTO){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
        List<Storage> storages = new ArrayList<>();
        if (null != storageMap) {
            Iterator<Map.Entry<String, Storage>> iterator = storageMap.entrySet().iterator();
            while (iterator.hasNext()) {
                Map.Entry<String, Storage> entry = iterator.next();
                Storage storage = entry.getValue();
                if (null != storage.getLandWayCode() && null != storage.getLocationId() && null != storage.getStorageAngle()) {
                    if (storage.getLandWayCode().equals(storageModifyDTO.getLandWayCode())
                            && storage.getLocationId().equals(storageModifyDTO.getLocationId())
                            && storage.getStorageAngle().equals(storageModifyDTO.getStorageAngle())) {
                        storages.add(storage);
                    }
                }

            }
        }
        return storages;
    }

    public List<Storage> findStorageByColumn(Integer siteId, String columnId) {
        CommonSiteMemory commonSiteMemory = this.commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
        List<Storage> storages = new ArrayList<>();
        if (null != storageMap) {
            Iterator<Map.Entry<String, Storage>> iterator = storageMap.entrySet().iterator();
            while(iterator.hasNext()) {
                Map.Entry<String, Storage> entry = iterator.next();
                Storage storage = entry.getValue();
                if (storage.getCode().startsWith(columnId)) {
                    storages.add(storage);
                }
            }
        }

        return storages;
    }

    public List<Storage> getAllStoragesByType(Integer siteId, String storageType){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        Map<String, Storage> storageMap = commonSiteMemory.getStorageMap();
        List<Storage> storages = new ArrayList<>();
        if (null != storageMap) {
            storages = storageMap.values().stream().filter(storage -> siteId.equals(storage.getSiteId()) && storageType.equals(storage.getStorageType().toString())).collect(Collectors.toList());
        }
        return storages;
    }

    /**
     * 根据巷道和点位获取所有的载具信息
     * @param landWayCode
     * @param locationId
     * @param siteId
     * @return
     */
    public List<StorageLoadInfo> getAllLoadsByStorage(String landWayCode, String locationId, Integer siteId, String storageAngle) {
        List<Storage> storageList = storageRepository.findAllByLandWayCodeAndLocationIdAndSiteIdAndStorageAngle(landWayCode, locationId,siteId, Integer.valueOf(storageAngle));
        List<StorageLoadInfo> storageLoadInfos = new ArrayList<>();
        StorageLoadInfo storageLoadInfo;
        for (Storage storage : storageList){
            storageLoadInfo = new StorageLoadInfo();
            storageLoadInfo.setStorage(storage);
            List<Load> loadList = loadRepository.findAllByStorageUniqueIdAndSiteId(storage.getId(), siteId);
            storageLoadInfo.setLoadList(loadList);
            storageLoadInfos.add(storageLoadInfo);
        }
        return storageLoadInfos;
    }

    /**
     * 按siteId删除储位
     * @param siteId
     */
    public void deleteStorageBySiteId(Integer siteId) {
        List<Storage> result =storageRepository.findAllBySiteId(siteId);
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        commonSiteMemory.getStorageMap().clear();
        List<String> storageIds = result.stream().map(Storage::getId).collect(Collectors.toList());
        this.deleteStorage(storageIds,siteId);
    }
}
