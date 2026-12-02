package com.dao.scene.custom.entity;

import com.dao.entity.vehicle.Container;
import lombok.Data;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.List;

@Data
public class CustomLoadParam {

    private String loadId;

    private String loadCode;

    private Integer angle;

    private String storageId;

    private List<String> from_storages;

    private List<String> to_storages;

    private List<String> from_vehicle_storages;

    private List<String> to_vehicle_storages;

    private String actionCode;

    private String actionId;

    public static CustomLoadParam covert(CustomLoadParam result,CustomLoadParam clone){
        result.setLoadId(clone.getLoadId());
        result.setAngle(clone.getAngle());
        result.setFrom_storages(clone.getFrom_storages());
        result.setFrom_vehicle_storages(clone.getFrom_vehicle_storages());
        result.setTo_storages(clone.getTo_storages());
        result.setTo_vehicle_storages(clone.getTo_vehicle_storages());
        result.setStorageId(clone.getStorageId());
        result.setLoadCode(clone.getLoadCode());
        result.setActionCode(clone.getActionCode());
        result.setActionId(clone.getActionId());
        return result;
    }

    public static List<CustomLoadParam> vehicleStorageCoverts(List<CustomLoadParam> results,List<CustomLoadParam> clones){
        if(!CollectionUtils.isEmpty(clones)){
            for(CustomLoadParam customLoadParam : clones){
                if(customLoadParam.getStorageId() != null){
                    CustomLoadParam result = results.get(Integer.parseInt(customLoadParam.getStorageId()));
                    covert(result,customLoadParam);
                }
            }
        }
        return results;
    }

    public static List<CustomLoadParam> vehicleContainerCoverts(List<Container> containers){
        List<CustomLoadParam> customLoadParams = new ArrayList<>();
        if(!CollectionUtils.isEmpty(containers)){
            for(Container container : containers){
                CustomLoadParam customLoadParam = new CustomLoadParam();
                customLoadParam.setLoadId(container.getLoadUniqueId());
                customLoadParam.setLoadCode(container.getLoadCode());
                customLoadParams.add(customLoadParam);
            }
        }
        return customLoadParams;
    }
}
