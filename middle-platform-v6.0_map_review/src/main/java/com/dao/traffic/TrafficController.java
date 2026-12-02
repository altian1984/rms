package com.dao.traffic;


import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.entity.path.ActionNode;
import com.dao.entity.path.PathNode;
import com.dao.entity.vehicle.Vehicle;
import com.dao.matrixMap.entity.MatrixMap;
import com.dao.matrixMap.entity.SysCell;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.TaskPathService;
import com.dao.template.service.FormTemplateService;
import com.dao.traffic.dto.LockArea;
import com.dao.traffic.dto.LockTask;
import com.dao.traffic.dto.PathActionTaskUIDTO;
import com.dao.traffic.dto.PathSearchResultDTO;
import com.dao.traffic.log.RunningLogService;
import com.dao.traffic.log.TrafficLockRunningLogDTO;
import com.dao.util.AssertUtils;
import com.dao.vehicle.service.AbstractServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 交通管控任务和小车信息
 */
@RestController
@Slf4j
@RequestMapping("/dao/traffic")
public class TrafficController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TrafficService trafficService;

    @Autowired
    private AbstractServiceImpl abstractService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private TrafficTaskService trafficTaskService;

    @Autowired
    private RunningLogService runningLogService;

    /**
     * 获取小车的任务路径
     *
     * @param vehicleCode
     * @param vehicleModel
     * @return
     */
    @GetMapping("/getPathByVehicleCode/{vehicleCode}/{vehicleModel}")
    public ResponseEntity<PathActionTaskUIDTO> getPathByVehicleCode(@PathVariable("vehicleCode") String vehicleCode, @PathVariable("vehicleModel") String vehicleModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        PathActionTask pathActionTask = trafficService.getPathActionTaskByVehicleCode(siteId, vehicleCode, vehicleModel);
        if (null != pathActionTask) {
            PathActionTaskUIDTO pathActionTaskUIDTO = new PathActionTaskUIDTO();
            pathActionTaskUIDTO.setV(pathActionTask.getVehicleUniqueId());
            pathActionTaskUIDTO.setSi(pathActionTask.getStartIndex());
            pathActionTaskUIDTO.setEi(pathActionTask.getEndIndex());
            List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
            if (!CollectionUtils.isEmpty(orderNodes)) {
                pathActionTaskUIDTO.setC(orderNodes.stream().map(a -> a.getNodePosition().getLocationId()).collect(Collectors.toList()));
            }
            return new ResponseEntity<>(pathActionTaskUIDTO, HttpStatus.OK);
        }
        return new ResponseEntity<>(HttpStatus.OK);
    }

    /**
     * 获取所有小车的任务路径
     *
     * @return
     */
    @GetMapping("/getAllPath")
    public ResponseEntity<List<PathActionTaskUIDTO>> getAllPath() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        Map<String, PathActionTask> pathActionTaskMap = trafficService.getPathActionTasks(siteId);
        List<PathActionTaskUIDTO> uiTask = new ArrayList<>();
        if (null != pathActionTaskMap) {
            Iterator<Map.Entry<String, PathActionTask>> entryIterator = pathActionTaskMap.entrySet().iterator();
            while (entryIterator.hasNext()) {
                Map.Entry<String, PathActionTask> entry = entryIterator.next();
                PathActionTask pathActionTask = entry.getValue();
                PathActionTaskUIDTO pathActionTaskUIDTO = new PathActionTaskUIDTO();
                pathActionTaskUIDTO.setV(pathActionTask.getVehicleUniqueId());
                pathActionTaskUIDTO.setSi(pathActionTask.getStartIndex());
                pathActionTaskUIDTO.setEi(pathActionTask.getEndIndex());
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                if (!CollectionUtils.isEmpty(orderNodes)) {
                    pathActionTaskUIDTO.setC(orderNodes.stream().map(a -> a.getNodePosition().getLocationId()).collect(Collectors.toList()));
                }
                uiTask.add(pathActionTaskUIDTO);
            }
        }
        return new ResponseEntity<>(uiTask, HttpStatus.OK);
    }

    /**
     * 批量获取多个小车的路径
     *
     * @param uniqueIds
     * @return
     */
    @GetMapping("/getPathByUniqueIds")
    public ResponseEntity<List<PathActionTaskUIDTO>> getPathByUniqueIds(@RequestParam("uniqueIds") List<String> uniqueIds) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<PathActionTaskUIDTO> uiTask = new ArrayList<>();
        if (!CollectionUtils.isEmpty(uniqueIds)) {
            Map<String, PathActionTask> pathActionTaskMap = trafficService.getPathActionTasks(siteId);
            for (String uniqueId : uniqueIds) {
                PathActionTask pathActionTask = pathActionTaskMap.get(uniqueId);
                if (null == pathActionTask) {
                    continue;
                }
                PathActionTaskUIDTO pathActionTaskUIDTO = new PathActionTaskUIDTO();
                pathActionTaskUIDTO.setV(pathActionTask.getVehicleUniqueId());
                pathActionTaskUIDTO.setSi(pathActionTask.getStartIndex());
                pathActionTaskUIDTO.setEi(pathActionTask.getEndIndex());
                List<OrderNode> orderNodes = pathActionTask.getOrderNodes();
                if (!CollectionUtils.isEmpty(orderNodes)) {
                    pathActionTaskUIDTO.setC(orderNodes.stream().map(a -> a.getNodePosition().getLocationId()).collect(Collectors.toList()));
                }
                uiTask.add(pathActionTaskUIDTO);
            }
        }
        return new ResponseEntity<>(uiTask, HttpStatus.OK);
    }


    /**
     * 申请交通管控锁格
     *
     * @param lockTask 申请锁格
     * @return 申请锁格
     * @throws Exception
     */
    @RequestMapping(value = "/applyLock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LockArea> applyLock(@RequestBody LockTask lockTask) throws Exception {
        PathActionTask pathActionTask = new PathActionTask();

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        List<PathNode> nodes = new LinkedList<>();
        ActionNode actionNode = new ActionNode("turn" , 0, true, LockLevel.BODY);
        actionNode.setSourceAngle(0);
        actionNode.setTargetAngle(45);
        actionNode.setTurnAction(true);
        PathNode pathNode1 = new PathNode(0,0,0, Collections.singletonList(actionNode));
        nodes.add(pathNode1);

//        PathNode pathNode2 = new PathNode(1000,0,1);
//        nodes.add(pathNode2);

        PathNode pathNode3 = new PathNode(2000,0,2);
        nodes.add(pathNode3);

        PathNode pathNode4 = new PathNode(3000,0,3);
        nodes.add(pathNode4);

//        PathNode pathNode5 = new PathNode(4000,0,4);
//        nodes.add(pathNode5);

        PathNode pathNode6 = new PathNode(5000,0,5);
        nodes.add(pathNode6);

        return new ResponseEntity(lockTask, HttpStatus.OK);
    }

    /**
     * 申请交通管控解锁
     *
     * @param lockAreaTask 申请解锁
     * @return 申请锁格
     * @throws Exception
     */
    @RequestMapping(value = "/unlock", method = RequestMethod.POST, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LockTask> unlockArea(@RequestBody LockTask lockAreaTask) throws Exception {
        PathActionTask pathActionTask = new PathActionTask();

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(lockAreaTask, HttpStatus.OK);
    }

    /**
     * 查询交通管控锁格结果
     *
     * @param lockTaskId 锁格任务id
     * @return 锁格信息
     * @throws Exception
     */
    @RequestMapping(value = "/getLockByTaskId/{lockTaskId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LockTask> getLockByTaskId(@PathVariable("lockTaskId") String lockTaskId) throws Exception {
        LockTask lockAreaTask = new LockTask();

        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(lockAreaTask, HttpStatus.OK);
    }

    /**
     * 查询所有小车实时锁格信息
     *
     * @return 锁格信息
     * @throws Exception
     */
    @RequestMapping(value = "/getTrafficLockingInfo", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, TrafficLockRunningLogDTO>> getTrafficLockRunningInfo() throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(runningLogService.getTrafficLockLogs(siteId), HttpStatus.OK);
    }

    /**
     * 查询指定小车实时锁格信息
     *
     * @return 锁格信息
     * @throws Exception
     */
    @RequestMapping(value = "/getTrafficLockingInfo/{vehicleUniqueId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<TrafficLockRunningLogDTO> getTrafficLockRunningInfo(@PathVariable("vehicleUniqueId") String vehicleUniqueId) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity(runningLogService.getTrafficLockLogByVehicleUniqueId(siteId, vehicleUniqueId), HttpStatus.OK);
    }

    /**
     * 查询指定小车实时锁格信息
     *
     * @return 锁格信息
     * @throws Exception
     */
    @RequestMapping(value = "/trySendVehicleTask/{vehicleUniqueId}", method = RequestMethod.GET, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity trySendVehicleTask(@PathVariable("vehicleUniqueId") String vehicleUniqueId) throws Exception {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        PathActionTask pathActionTask = commonSiteMemoryManager.getSiteMemory(siteId).getPathActionTaskMap().get(vehicleUniqueId);
        if(pathActionTask != null){
            pathActionTask.setSendForLogin(true);
        }
        return new ResponseEntity(HttpStatus.OK);
    }

    @Autowired
    TaskPathService taskPathService;

    // 查询两点间的路径
    @GetMapping("/getPathBetweenPoints")
    public ResponseEntity<PathSearchResultDTO> getPathBetweenTwoPoints(
            @RequestParam("startPoint") String startPoint,
            @RequestParam("endPoint") String endPoint,
            @RequestParam("vehicleModel") String vehicleModel

    ) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId, scene);

        PathSearchResultDTO pathBetweenTwoPoints = taskPathService.getPathBetweenTwoPoints(siteId, vehicleModel, startPoint, endPoint);
        return new ResponseEntity<>(pathBetweenTwoPoints, HttpStatus.OK);
    }

}
