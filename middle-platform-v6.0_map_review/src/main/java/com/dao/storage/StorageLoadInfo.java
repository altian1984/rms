package com.dao.storage;

import com.dao.entity.load.Load;
import com.dao.entity.storage.Storage;
import com.dao.entity.storage.StorageType;
import lombok.Data;

import java.util.List;

@Data
public class StorageLoadInfo {
    /**
     * 储位信息
     */
    private Storage storage;
    /**
     * 储位上的载具
     */
    private List<Load> loadList;
}
