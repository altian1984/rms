package com.dao.entity.lock;

import com.dao.entity.geometry.Position;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * @author Jie.Tan
 * @date 2022/11/1 6:25 PM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoadGeoModel {

    String loadUniqueID;
    String loadCode;
    String loadType;
    String taskId;
    String storageId;
    String locationId;

    int depth; // 深度
    int width; // 宽度
    int height; // 高度

    Position position;
    float angle = 90.0f;
    long addTimestamp;

    public Map<String, String> attributes = new ConcurrentHashMap<>();

    public LoadGeoModel(String loadUniqueID) {
        this.loadUniqueID = loadUniqueID;
    }

    public LoadGeoModel(String loadUniqueID, int depth, int width) {
        this.loadUniqueID = loadUniqueID;
        this.depth = depth;
        this.width = width;
    }

    public LoadGeoModel(String loadUniqueID, int depth, int width, int height) {
        this.loadUniqueID = loadUniqueID;
        this.depth = depth;
        this.width = width;
        this.height = height;
    }

    public void setSize(int l, int w) {
        this.depth = l;
        this.width = w;
    }

    public void setSize(int l, int w, int h) {
        this.depth = l;
        this.width = w;
        this.height = h;
    }

    public void clearTaskId() {
        this.taskId = null;
    }

    public void clearLoadUniqueID() {
        this.loadUniqueID = null;
    }

    public void clearLocationId() {
        this.locationId = null;
    }

    public long getAddTimestamp() {
        return addTimestamp;
    }

    public void setAddTimestamp(long addTimestamp) {
        this.addTimestamp = addTimestamp;
    }
}
