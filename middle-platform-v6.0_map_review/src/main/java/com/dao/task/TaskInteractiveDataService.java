package com.dao.task;

import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.dto.VehicleTaskInteractiveDataDTO;
import com.dao.task.entity.VehicleTaskInteractiveData;
import com.dao.task.entity.VehicleTaskInteractiveDetailData;
import com.dao.task.entity.VehicleTaskInteractiveStepData;
import com.dao.util.Constant;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.validation.ConstraintViolation;
import javax.validation.Validation;
import javax.validation.Validator;
import java.util.List;
import java.util.Set;

/**
 * 小车交互信息
 *
 * @author wallen
 * @date 2023/11/2 15:51
 */
@Slf4j
@Service
public class TaskInteractiveDataService {
    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    /**
     * 记录交互数据
     *
     * @param interactiveDataDTO
     */
    @Async
    public void recordInteractiveData(VehicleTaskInteractiveDataDTO interactiveDataDTO) {
        if(null == interactiveDataDTO) {
            rmsLogService.error(null, "recordInteractiveData parameter is null");
            return;
        }
        // 参数校验
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        Set<ConstraintViolation<VehicleTaskInteractiveDataDTO>> violations = validator.validate(interactiveDataDTO);
        if (!violations.isEmpty()) {
            // Handle validation errors
            StringBuilder errorMessage = new StringBuilder();
            for (ConstraintViolation<VehicleTaskInteractiveDataDTO> violation : violations) {
                errorMessage.append(violation.getPropertyPath()).append(": ").append(violation.getMessage()).append(" ");
            }
            rmsLogService.error(null, "recordInteractiveData parameter is error:[{}], "
                    + "interactiveDataDTO[{}]", errorMessage.toString(), Util.GSON.toJson(interactiveDataDTO));
            return;
        }
        String orderId = interactiveDataDTO.getOrderId();
        String[] split = orderId.split(Constant.HYPHEN);
        if (split.length != 2) {
            rmsLogService.error(null, "recordInteractiveData parameter is error:[{}], ",
                    Util.GSON.toJson(interactiveDataDTO));
            return;
        }
        String taskId = split[0];
        Integer step;
        try {
            step = Integer.valueOf(split[1]);
        } catch (Exception e) {
            e.printStackTrace();
            rmsLogService.error(null, "recordInteractiveData parameter is error:[{}], ",
                    Util.GSON.toJson(interactiveDataDTO));
            return;
        }

//        rmsLogService.debug(interactiveDataDTO.getSiteId(), "recordInteractiveData parameter:[{}]",
//                Util.GSON.toJson(interactiveDataDTO));

        CommonSiteMemory siteMemory = commonSiteMemoryManager.getSiteMemory(interactiveDataDTO.getSiteId());
        VehicleTaskInteractiveData interactiveData = siteMemory.getInteractiveData(interactiveDataDTO.getMapKey());
        //如果没有记录，或者任务变化了，重置一条新记录
        if (interactiveData == null || !taskId.equals(interactiveData.getTaskId())) {
            interactiveData = new VehicleTaskInteractiveData();
            BeanUtils.copyProperties(interactiveDataDTO,interactiveData);
            interactiveData.setTaskId(taskId);
            siteMemory.setInteractiveData(interactiveData);
        }
        VehicleTaskInteractiveStepData interactiveStepData = interactiveData.getInteractiveStepDataMap().get(step);
        if (interactiveStepData == null) {
            interactiveStepData = new VehicleTaskInteractiveStepData();
            interactiveStepData.setStep(step);
            interactiveData.getInteractiveStepDataMap().put(step, interactiveStepData);
        }
        List<VehicleTaskInteractiveDetailData> interactiveDetailDataList = interactiveStepData.getInteractiveDetailDataList();
        //新增记录
        VehicleTaskInteractiveDetailData interactiveDetailData = new VehicleTaskInteractiveDetailData();
        BeanUtils.copyProperties(interactiveDataDTO,interactiveDetailData);
        interactiveDetailDataList.add(interactiveDetailData);
    }
}
