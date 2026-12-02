package com.dao.storage;


import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;

import java.util.List;

public interface StorageInterface {

    StorageType saveStorageType(StorageType storageType);

    void deleteStorageType(StorageType storageType);

    List<Storage> saveStorages(Integer siteId,List<Storage> storages);

    void deleteStorageById(Integer siteId,List<String> ids);
}
