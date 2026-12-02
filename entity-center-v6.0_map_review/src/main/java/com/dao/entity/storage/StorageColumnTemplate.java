package com.dao.entity.storage;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoStorageColumnTemplate")
@Component("StorageColumnTemplate")
public class StorageColumnTemplate extends BaseEntity {

    @Id
    private String id;
    private Integer siteId;
    private String name;
    private Map<Integer, Integer> clearanceMap;
    private Integer groundClearance;
    private Integer layers;
    private List<String> supportLoadTypes;
    private Map<Integer, String> templateMap;
    private Map<Integer, Integer> fetchOffsetMap;
    private Map<Integer, Integer> groundClearanceMap;

}
