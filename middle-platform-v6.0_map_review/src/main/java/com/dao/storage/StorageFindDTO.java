package com.dao.storage;

import com.dao.entity.storage.StorageType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class StorageFindDTO {

    private StorageType storageType;

    private String storageCode;

    private String scanCode;

    private String interActiveCode;
}
