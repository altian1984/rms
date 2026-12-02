package com.dao.entity.lock;

import com.dao.entity.geometry.Position;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * @author Jie.Tan
 * @date 2022/10/31 10:40 AM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StorageContainer {

    float xLength;
    float yLength;
    float zLength;

    String storageId;
    String taskId;
//    String loadUniqueId;
    String locationId;

    Position position;

    List<LoadGeoModel> loadList = new CopyOnWriteArrayList<>();

    public Map<String, String> attributes = new HashMap<>();

    public void clearTaskId() {
        this.taskId = null;
    }

    public void clearLocationId() {
        this.locationId = null;
    }

}
