package com.dao.scene.custom.entity;


import com.dao.resource.entity.AppointResource;
import lombok.Data;

import java.util.List;

@Data
public class CustomEnd {

    //code 唯一
    private String code;

    //自定义节点类别
    private CustomType customType = CustomType.END;

    //是否执行默认的end事件流程 查看指定车任务/查看指定货架任务/查看是否需要去待命点/查看是否需要去休息点
    //private Boolean runDefaultEnd = true;

    //返回区域
    private List<AppointResource> backZone;

    //重车返回区域
    private List<AppointResource> heavyBackZone;

    //查看是否需要充电/查看
    private Boolean vehicleNeedCharge = true;

    //是否跳过该步骤
    private Boolean skip = false;

    //备注
    private String remark;
}
