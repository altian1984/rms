package com.dao.common.lock;

import com.dao.common.ProgramConstant;
import com.dao.common.Program;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class LockLoadParam {
    @Program(code = "loadCode",name = "loadCode",desc = "载具code")
    private String loadCode;

    @Program(code = "loadType",name = "loadType",desc = "载具类型")
    private String loadType;

    @Program(code = "taskId",name = "taskId",desc = "任务id")
    private String taskId;

    @Program(code = "lockFlag",name = "lockFlag",desc = "是否锁中",type = ProgramConstant.BOOLEAN)
    private boolean lockFlag;
}
