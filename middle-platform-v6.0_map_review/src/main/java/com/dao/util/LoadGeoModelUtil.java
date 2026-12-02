package com.dao.util;

import com.dao.entity.geometry.Position;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadSpecification;
import com.dao.entity.lock.LoadGeoModel;
import org.springframework.util.CollectionUtils;

import java.util.List;

public class LoadGeoModelUtil {
    /**
     * 根据载具对象生成载具在容器中的立体模型
     *
     * @param locationId
     * @param taskId
     * @param y
     * @return
     */
    public static LoadGeoModel convertLoadToGeoModel(Integer siteId,String storageId,String locationId, String taskId, String loadCode, LoadSpecification loadSpecification,Integer x, Integer y,Integer z,float angle){
        LoadGeoModel loadGeoModel = new LoadGeoModel();
        loadGeoModel.setLoadUniqueID(Util.createId(siteId,loadSpecification.getLoadTypeCode(),loadCode));
        loadGeoModel.setLoadCode(loadCode);
        loadGeoModel.setLoadType(loadSpecification.getLoadTypeCode());
        loadGeoModel.setTaskId(taskId);
        loadGeoModel.setLocationId(locationId);
        loadGeoModel.setStorageId(storageId);
        loadGeoModel.setDepth(loadSpecification.getWidth());
        loadGeoModel.setWidth(loadSpecification.getLength());
        loadGeoModel.setHeight(loadSpecification.getHeight());
        loadGeoModel.setPosition(new Position(x, y, z));
        loadGeoModel.setAngle(angle);
        return loadGeoModel;
    }

    /**
     * 获取容器载具深度
     * @param loadUniqueId
     * @param loadLength
     * @param storageDepth
     * @param loadGeoModels
     * @return
     */
    public static Integer getStorageDepth(String loadUniqueId,Integer loadLength,Integer storageDepth,List<LoadGeoModel> loadGeoModels){
        int depth = storageDepth;
        if(!CollectionUtils.isEmpty(loadGeoModels)){
            int minDepth = depth;
            for(LoadGeoModel loadGeoModel : loadGeoModels){
                int loadDepth = loadGeoModel.getPosition().getY()-loadGeoModel.getDepth()/2;
                if(loadGeoModel.getLoadUniqueID().equals(loadUniqueId)){
                    break;
                }else{
                    if(minDepth > loadDepth){
                        minDepth = loadDepth;
                    }
                }
            }
            depth = minDepth - 100;
        }
        return depth-loadLength/2;
    }
}
