package com.dao.vehicle.dto;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.metadata.BaseRowModel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VehicleErrorRecordExcelDTO extends BaseRowModel {
    @ExcelProperty(value = "小车CODE", index = 0)
    private String vehicleCode;

    @ExcelProperty(value = "最近上报", index = 1)
    private String lastTime;

    @ExcelProperty(value = "首发时间", index = 2)
    private String createTime;

    @ExcelProperty(value = "故障名称", index = 3)
    private String errorCode;

    @ExcelProperty(value = "故障内容", index = 4)
    private String errorContent;//错误内容

    @ExcelProperty(value = "任务ID", index = 5)
    private String taskId;

    @ExcelProperty(value = "步骤", index = 6)
    private Integer step;

    @ExcelProperty(value = "合计", index = 7)
    private Integer count = 1;

}
