package com.dao.storage;

import com.dao.common.log.RMSLogService;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageModel;
import com.dao.entity.storage.StorageType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class StorageInterfaceImpl implements StorageInterface {

    private RMSLogService rmsLogService;

    @Autowired
    private void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    protected StorageTypeRepository storageTypeRepository;

    @Autowired
    protected StorageModelRepository storageModelRepository;

    @Autowired
    protected StorageRepository storageRepository;

    @Override
    public StorageType saveStorageType(StorageType storageType) {
        return storageTypeRepository.save(storageType);
    }

    @Override
    public void deleteStorageType(StorageType storageType) {
        storageTypeRepository.delete(storageType);
    }

    @Override
    public List<Storage> saveStorages(Integer siteId,List<Storage> storages) {
        return storageRepository.saveAll(storages);
    }

    @Override
    public void deleteStorageById(Integer siteId,List<String> ids) {
        storageRepository.deleteByIdIn(ids);
    }
}
