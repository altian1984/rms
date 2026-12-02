package com.dao.common.lock;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import com.dao.entity.load.Load;
import com.dao.entity.lock.LockRes;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockStorageParam {

    private Integer siteId;

    @Program(code = "storageCode",name = "storageCode",desc = "储位code")
    private String storageCode;

    @Program(code = "storageType",name = "storageType",desc = "储位类型")
    private String storageType;

    @Program(code = "locationId",name = "locationId",desc = "储位所在地图点位")
    private String locationId;

    @Program(code = "taskId",name = "taskId",desc = "任务id")
    private String taskId;

    @Program(code = "load",name = "load",desc = "载具详情",type = ProgramConstant.OBJECT)
    private Load load;

    @Program(code = "lockFlag",name = "lockFlag",desc = "是否锁中",type = ProgramConstant.OBJECT)
    private LockRes lockFlag;

}
