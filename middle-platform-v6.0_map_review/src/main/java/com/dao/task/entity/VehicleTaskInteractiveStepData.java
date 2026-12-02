package com.dao.task.entity;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 任务-小车交互数据-步骤
 *
 * @author wallen
 * @date 2023/11/2 15:24
 */
@Data
public class VehicleTaskInteractiveStepData {

    private Integer step;

    /**
     * 详情数据
     */
    private List<VehicleTaskInteractiveDetailData> interactiveDetailDataList = new ArrayList<>();
}
