package com.dao.scene.custom;

import com.dao.entity.path.TaskStatus;
import com.dao.entity.vehicle.VehicleInfo;
import com.dao.entity.vehicle.VehicleType;
import com.dao.matrixMap.dto.AStarPathDTO;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemory;
import com.dao.scene.custom.entity.CustomAction;
import com.dao.scene.custom.entity.CustomLoadParam;
import com.dao.scene.custom.entity.CustomTask;
import com.dao.scene.custom.entity.CustomWaitAction;
import com.dao.task.dto.MemoryNeedLockDTO;
import com.dao.task.entity.TaskLimiter;
import com.dao.task.entity.VehicleTask;
import com.dao.task.entity.VehicleTaskPrepare;
import com.dao.traffic.PathActionTask;

import java.util.List;
import java.util.Map;

public interface StepTaskHandler {


    Boolean prepare(VehicleTaskPrepare resultDTO, VehicleTask vehicleTask, VehicleInfo vehicleInfo, Map<String, Object> actualTarget,
                    CustomAction customAction, Map<String, CustomAction> customPreActions, List<TaskLimiter> taskLimiters,
                    CommonSiteMemory commonSiteMemory, String paramKey, String actionCode, MemoryNeedLockDTO memoryNeedLockDTO,
                    List<CustomLoadParam> vehicleContainers, SysCell currentCell, String mapScopeCode, String nextActionCode, int index);

    PathActionTask execute(VehicleInfo vehicleInfo, VehicleType vehicleType,
                           Integer currentTaskStep, String paramKey, String actionCode, Map<String, CustomAction> customActions, Map<String, CustomWaitAction> customWaits,
                           Map<String,Object> appointTargetMap, CommonSiteMemory commonSiteMemory,
                           VehicleTask vehicleTask, CustomTask customTask);


    PathActionTask getStepTaskTargetLocation(VehicleInfo vehicleInfo, VehicleType vehicleType,
                                             Integer currentTaskStep, String paramKey, String actionCode, Map<String, CustomAction> customActions, Map<String, CustomWaitAction> customWaits,
                                             Map<String,Object> appointTargetMap, CommonSiteMemory commonSiteMemory,
                                             VehicleTask vehicleTask, CustomTask customTask);

    PathActionTask buildStepTaskPath(PathActionTask pathActionTask, AStarPathDTO aStarPathDTO, String vehicleId, CommonSiteMemory commonSiteMemory);

    TaskStatus end(VehicleTask vehicleTask, Integer currentStepId, CommonSiteMemory commonSiteMemory);
}
