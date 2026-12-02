package com.dao.vehicle.service;

import com.dao.dto.base.ResultDTO;
import com.dao.entity.vehicle.VehicleToolingModel;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.vehicle.repository.VehicleToolingModelRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 小车工装模型
 *
 * @author wallen
 * @date 2024/5/9 14:41
 */
@Slf4j
@Service
public class VehicleToolingModelService {
    @Autowired
    private VehicleToolingModelRepository vehicleToolingModelRepository;
    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    public ResultDTO<Object> save(Integer siteId, VehicleToolingModel vehicleToolingModel) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        vehicleToolingModel.setSiteId(siteId);
        if (StringUtils.isEmpty(vehicleToolingModel.getId())){
            vehicleToolingModel.setCreatedByUser(UserThreadLocalManager.getUserName());
            vehicleToolingModel.setCreateTime(LocalDateTime.now());
        } else {
            VehicleToolingModel vehicleToolingModelOld
                    = commonSiteMemory.getVehicleToolingModelMap().get(vehicleToolingModel.getId());
            if (vehicleToolingModelOld != null){
                vehicleToolingModel.setCreatedByUser(vehicleToolingModelOld.getCreatedByUser());
                vehicleToolingModel.setCreateTime(vehicleToolingModelOld.getCreateTime());
            }
        }
        vehicleToolingModel.setUpdatedByUser(UserThreadLocalManager.getUserName());
        vehicleToolingModel.setUpdateTime(LocalDateTime.now());
        VehicleToolingModel save = vehicleToolingModelRepository.save(vehicleToolingModel);
        commonSiteMemory.getVehicleToolingModelMap().put(save.getId(), save);
        return ResultDTO.success();
    }

    public ResultDTO<List<VehicleToolingModel>> list(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<VehicleToolingModel> collect = new ArrayList<>(commonSiteMemory.getVehicleToolingModelMap().values());
        ResultDTO<List<VehicleToolingModel>> result = ResultDTO.success();
        result.setData(collect);
        return result;
    }

    public ResultDTO<Object> delete(Integer siteId, String id) {
        //检查当前工装模型是否绑定了小车
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        long count = commonSiteMemory.getVehicleInfoMap().values().stream().filter(item -> Objects.equals(id, item.getToolingModelId())).count();
        if (count > 0) {
            //"当前模型有绑定的小车，无法删除！"
            return ResultDTO.fail();
        }
        commonSiteMemory.getVehicleToolingModelMap().remove(id);
        vehicleToolingModelRepository.deleteById(id);
        return ResultDTO.success();
    }
}
