package com.dao.storage;

import com.dao.common.log.RMSLogService;
import com.dao.entity.storage.StorageColumnTemplate;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Slf4j
public class StorageColumnTemplateService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private StorageColumnTemplateRepository storageColumnTemplateRepository;



    public StorageColumnTemplate saveStorageColumnTemplate(StorageColumnTemplate storageColumnTemplate) {
        return storageColumnTemplateRepository.save(storageColumnTemplate);
    }

    public List<StorageColumnTemplate> getAllStorageColumnTemplate(Integer siteId) {
        return  storageColumnTemplateRepository.findAllBySiteId(siteId);
    }

    public StorageColumnTemplate getStorageColumnTemplateById(String id) {
        return  storageColumnTemplateRepository.findById(id).orElse(null);
    }

    public void deleteStorageColumnTemplateById(String id) {
        storageColumnTemplateRepository.deleteById(id);
    }
}
