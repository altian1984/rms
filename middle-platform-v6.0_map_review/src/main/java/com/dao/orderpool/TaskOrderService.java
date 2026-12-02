package com.dao.orderpool;


import com.dao.util.Constant;
import com.dao.util.MatrixMapUtil;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import com.google.common.collect.Lists;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.action.ParamType;
import com.dao.entity.load.Load;
import com.dao.entity.load.LoadType;
import com.dao.entity.path.TaskStatus;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.load.LoadService;
import com.dao.matrixMap.MatrixMapService;
import com.dao.matrixMap.entity.Layout;
import com.dao.matrixMap.entity.logic.Station;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.resource.entity.AppointResource;
import com.dao.scene.custom.CustomTaskService;
import com.dao.station.StationService;
import com.dao.station.StationTask;
import com.dao.task.TaskService;
import com.dao.task.entity.VehicleTask;
import com.dao.template.service.FormTemplateService;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import lombok.extern.slf4j.Slf4j;
import org.bson.types.ObjectId;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class TaskOrderService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private TaskOrderRepository taskOrderRepository;

    @Autowired
    private TaskOrderHistoryRepository taskOrderHistoryRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private CustomTaskService customTaskService;

    @Autowired
    private FormTemplateService formTemplateService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private LoadService loadService;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private StationService stationService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private MatrixMapService matrixMapService;

    /**
     * 保存外部调用的订单池订单结构
     * @param siteId
     * @param loadOrderDTOs
     * @return
     */
    public List<LoadOrderDTO> saveApiTaskOrders(Integer siteId,List<LoadOrderDTO> loadOrderDTOs){
        List<LoadOrderDTO> loadOrderDTOS = new ArrayList<>();
        if(!CollectionUtils.isEmpty(loadOrderDTOs)){
            for(LoadOrderDTO loadOrderDTO : loadOrderDTOs){
                if (loadOrderDTO.getCustomOrderCode() == null){
                    loadOrderDTO.setCustomOrderCode(ObjectId.get().toString());
                }
//                if (loadOrderDTO.getOrderId() == null){
//                    loadOrderDTO.setOrderId(ObjectId.get().toString());
//                }
                String mode = loadOrderDTO.getMode();
                if (!StringUtils.isEmpty(mode) && mode.contains("CT")) {
                    String customTaskCode = mode.substring(3);
                    loadOrderDTO.setCustomTaskCode(customTaskCode);
                }
                loadOrderDTOS.add(loadOrderDTO);
            }
            List<LoadOrderDTO> loadOrderDTOList = this.saveTaskOrders(siteId, loadOrderDTOS);
            return loadOrderDTOList;
        }
        return loadOrderDTOS;
    }

    /**
     * 保存载具订单
     * @param siteId
     * @param loadOrderDTOs
     * @return
     */
    public List<LoadOrderDTO> saveTaskOrders(Integer siteId,List<LoadOrderDTO> loadOrderDTOs){
        if(!CollectionUtils.isEmpty(loadOrderDTOs)){
            List<LoadOrderDTO> loadOrderDTOS = new ArrayList<>();
            List<TaskOrder> taskOrders = new ArrayList<>();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
            for(LoadOrderDTO loadOrderDTO : loadOrderDTOs){
                if(layout == null){
                    loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_NOMAP);
                    loadOrderDTOS.add(loadOrderDTO);
                    continue;
                }

                if(loadOrderDTO.getCustomOrderCode() == null){
                    loadOrderDTO.setCustomOrderCode(ObjectId.get().toString());
                }
//                if(loadOrderDTO.getOrderId() == null){
//                    List<TaskOrder> taskOrderList = taskOrderRepository.findBysiteIdAndOrderId(siteId, loadOrderDTO.getOrderId());
//                    if(!CollectionUtils.isEmpty(taskOrderList)){
//                        loadOrderDTO.setResponse("-1",MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERIDALREADYEXIST);
//                        loadOrderDTOS.add(loadOrderDTO);
//                        continue;
//                    }
//                }
//                if(loadOrderDTO.getCustomOrderCode() == null){
//                    loadOrderDTO.setResponse("-1",MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERNOORDERCODE);
//                    loadOrderDTOS.add(loadOrderDTO);
//                    continue;
//                }
                List<Object> loads = loadOrderDTO.getOrderLoads();
                if(CollectionUtils.isEmpty(loads)){
                    loadOrderDTO.setResponse(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_TASK_ORDERTASK_ORDERNOLOAD);
                    loadOrderDTOS.add(loadOrderDTO);
                    continue;
                }

                TaskOrderHandler taskOrderHandler = taskOrderHandler(loadOrderDTO.getMode());
                List<TaskOrder> orders = taskOrderHandler.checkTaskOrder(commonSiteMemory,loadOrderDTO,loadOrderDTOS);
                if (!CollectionUtils.isEmpty(orders)){
                    taskOrders.addAll(orders);
                    loadOrderDTO.setResponse(ResultCode.SUCCESS.getCode(), ResultCode.SUCCESS.getDesc());
                    loadOrderDTOS.add(loadOrderDTO);
                }
            }
            if(!CollectionUtils.isEmpty(taskOrders)){
                List<TaskOrder> results = taskOrderRepository.saveAll(taskOrders);
                commonSiteMemory.saveTaskOrders(results);
            }
            return loadOrderDTOS;
        }
        return null;
    }

    public TaskOrderHandler taskOrderHandler(String item){
        TaskOrderHandler sortHandle = null;
        try {
            sortHandle = SpringUtil.getBean(Constant.TASK_ORDER+item,TaskOrderHandler.class);
        }catch (Exception e){
            //rmsLogService.error(siteId,"无法使用配置的订单排序:{}，准备使用默认的排序,原因是;{}!",sortMethod,Util.getExceptionInfo(e));
        }
        if(sortHandle == null){
            sortHandle = SpringUtil.getBean(Constant.TASK_ORDER+ "NORMAL",TaskOrderHandler.class);
        }
        return sortHandle;
    }

    /**
     * 保存订单
     * @param taskOrder
     */
    public TaskOrder saveTaskOrder(TaskOrder taskOrder){


        //todo  判断载具搬运任务是否存在
        synchronized (taskOrder.getOrderCode()){
            if(taskOrder.getPriority() == null){
                taskOrder.setPriority(5);
            }
            String loadCode = taskOrder.getLoadCode();
            String loadType = taskOrder.getLoadType();
            if((loadCode == null || loadType == null) && (taskOrder.getSource() == null || taskOrder.getSourceType() == null)){
                //todo 反馈订单未提供载具
            }
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(taskOrder.getSiteId());
            String loadUniqueId = Util.createId(taskOrder.getSiteId(),loadType,loadCode);
            Load load = commonSiteMemory.getLoadById(loadUniqueId);
            if(load == null){
                //todo 反馈当前载具不存在
            }
            if(taskOrder.getTarget() == null || taskOrder.getTargetType() == null){
                //todo 反馈订单未提供目标
            }
            Layout layout = matrixMapService.getCachedActiveMapBySiteId(commonSiteMemory.getSiteId());
            if(layout == null){
                //todo 当前未有激活地图
            }
            if(taskOrder.getTargetType()!=null){
                if(taskOrder.getTargetType().equals(ParamType.CELL.toString())){
                    if(layout != null && layout.getSysCellMap().get(taskOrder.getTarget()) == null){
                        //todo 指定的目标点不存在
                    }
                }else if(taskOrder.getTargetType().equals(ParamType.STATION.toString())){
                    Station station = MatrixMapUtil.getStationByStationCode(layout,taskOrder.getTarget());
                    if(station == null){
                        //todo 指定目标站点不存在
                    }
                }/*else if(taskOrder.getTargetType().equals(ParamType.STORAGE.toString())){
                Storage storage = commonSiteMemory.getStorageById(taskOrder.getTarget());
                if(storage == null){
                    //todo 指定目标储位不存在
                }
            }*/
            }
            TaskOrderHandler taskOrderHandler = taskOrderHandler(taskOrder.getOrderItem());
            if(taskOrderHandler != null){
                TaskOrder result = taskOrderHandler.submit(taskOrder);
                if(result != null && result.getId() != null){
                    return result;
                }
            }
            //todo 可能会推送收到订单
        }
        return null;
    }

    public TaskStatus initTaskOrder(TaskOrder taskOrder){
        TaskOrderHandler taskOrderHandler = taskOrderHandler(taskOrder.getOrderItem());
        if(taskOrderHandler != null){
            return taskOrderHandler.init(taskOrder);
        }
        return TaskStatus.New;
    }

    /**
     * 订单准备阶段
     * @param siteId
     */
    public void taskOrderPrepare(Integer siteId){
        if (commonSiteMemoryManager.isSystemLock()){
            try {
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                Layout layout = matrixMapService.getCachedActiveMapBySiteId(siteId);
                if(layout == null){
                   // throw new RMSException("-1","当前site没有地图");
                    return;
                }
                //将需要prepare的订单转移到准备池
                List<TaskOrder> taskOrders = commonSiteMemory.getAllPrepareTaskOrder();
                if(!CollectionUtils.isEmpty(taskOrders)){
                    for(TaskOrder taskOrder : taskOrders){
                        TaskOrderHandler taskOrderHandler = taskOrderHandler(taskOrder.getOrderItem());
                        if(taskOrderHandler != null){
                            taskOrderHandler.submit(taskOrder);
                            commonSiteMemory.removePrepareTaskOrder(taskOrder.getId());
                        }
                    }
                }
                //todo 订单排序
                List<TaskOrder> taskOrderList = commonSiteMemory.getAllTaskOrder();

                Map<String,List<TaskOrder>> orderMap = taskOrderList.stream().collect(Collectors.toMap(TaskOrder::getOrderItem, Lists::newArrayList, (List<TaskOrder> newValueList, List<TaskOrder> oldValueList) ->
                {
                    oldValueList.addAll(newValueList);
                    return oldValueList;
                }));



                Iterator<String> itemIter = orderMap.keySet().iterator();
                while (itemIter.hasNext()){
                    String item = itemIter.next();
                    rmsLogService.trace(siteId,"开始轮训[{}]订单信息!",item);
                    try {
                        List<TaskOrder> orders = orderMap.get(item);
                        TaskOrderHandler sortHandle = taskOrderHandler(item);
                        if(sortHandle != null){
                            orders = sortHandle.sortTaskOrder(siteId,orders);
                            sortHandle.doPrepareLoop(siteId,commonSiteMemory,orders);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"轮训[{}]池订单出现异常:{}",item,Util.getExceptionInfo(e));
                    }
                }
            }catch (Exception e){
                rmsLogService.error(siteId,"订单线程处理出现异常:{}",Util.getExceptionInfo(e));
            }
        }
    }

    /**
     * execute池
     * @param siteId
     */
    public void doExecuteLoop(Integer siteId) {

        if (commonSiteMemoryManager.isSystemLock()) {
            try {
                //TODO 将site所以任务集合或者每个site起一个线程
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
                List<TaskOrder> taskOrders = commonSiteMemory.getAllExecuteTaskOrder();
                Map<String,List<TaskOrder>> orderMap = taskOrders.stream().collect(Collectors.toMap(TaskOrder::getOrderItem, Lists::newArrayList, (List<TaskOrder> newValueList, List<TaskOrder> oldValueList) ->
                {
                    oldValueList.addAll(newValueList);
                    return oldValueList;
                }));
                Iterator<String> itemIter = orderMap.keySet().iterator();
                while (itemIter.hasNext()) {
                    String item = itemIter.next();
                    try {
                        List<TaskOrder> orders = orderMap.get(item);
                        TaskOrderHandler sortHandle = taskOrderHandler(item);
                        if(sortHandle != null){
                            sortHandle.doExecuteLoop(siteId,commonSiteMemory,orders);
                        }
                    }catch (Exception e){
                        rmsLogService.error(siteId,"执行[{}]池订单出现异常:{}",item,Util.getExceptionInfo(e));
                    }
                }
            } catch (Throwable e) {
                rmsLogService.errorOnly(siteId, e, "Task Order Execute 阶段轮询线程出错[{}]", e.getMessage());
            }
        }
    }


    public List<TaskOrder> getTaskOrders(Integer siteId,String orderCode,List<TaskStatus> taskStatuses){
        return taskOrderRepository.getTaskOrders(siteId,orderCode,taskStatuses);
    }

    public List<TaskOrder> getTaskOrdersByStatus(Integer siteId,List<TaskStatus> taskStatuses){
        return taskOrderRepository.getTaskOrdersByStatus(siteId,taskStatuses);
    }

    public List<TaskOrder> getTaskOrderByOrderCode(Integer siteId,String orderCode){
        return taskOrderRepository.findBySiteIdAndOrderCode(siteId,orderCode);
    }

    public TaskOrder getTaskOrderById(String orderId){
        return taskOrderRepository.findById(orderId).orElse(null);
    }

    /**
     * 订单池查询
     * @param
     * @return
     */
    public List<TaskOrder> getTaskOrderPool(Integer siteId) {
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        List<TaskOrder> taskOrders = new ArrayList<>();
        taskOrders.addAll(commonSiteMemory.getAllPrepareTaskOrder());
        taskOrders.addAll(commonSiteMemory.getAllTaskOrder());
        taskOrders.addAll(commonSiteMemory.getAllExecuteTaskOrder());
        Map<String,LoadType> allLoadType = loadService.getAllLoadType(siteId).stream().collect(Collectors.toMap(LoadType::getCode, Function.identity(),(k1,k2)->k1));
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for (TaskOrder taskOrder : taskOrders){
            String loadType = taskOrder.getLoadType();
            if (loadType != null){
                LoadType type = allLoadType.get(loadType);
                if(type != null){
                    String typeName = i18nService.getValueFromI18nByLanguage(type.getName(), userLanguage);
                    taskOrder.setLoadTypeName(typeName);
                }
            }
            TaskOrder order = commonSiteMemory.getTaskOrderMap().get(taskOrder.getId());
            if(order != null){
                taskOrder.setPrepareFailedKey(order.getPrepareFailedKey());
                taskOrder.setPrepareFailedParams(order.getPrepareFailedParams());
                if(order.getPrepareFailedKey() != null){
                    String value = order.getPrepareFailedKey();
                    List<String> params = order.getPrepareFailedParams();
                    String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                    if(translateValue != null){
                        if(CollectionUtils.isEmpty(params)){
                            params = new ArrayList<>();
                        }
                        List<String> reasonParam = new ArrayList<>();
                        for(String failedParam: params){
                            String translateParam = i18nService.getValueFromI18nByLanguage(failedParam, UserThreadLocalManager.getUserLanguage());
                            if(translateParam == null){
                                translateParam = "";
                            }
                            reasonParam.add(translateParam);
                        }
                        FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                        taskOrder.setPrepareFailedReason(ft.getMessage());
                    }
                }
            }else {
                String value = taskOrder.getPrepareFailedKey();
                List<String> params = taskOrder.getPrepareFailedParams();
                String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                if(translateValue != null){
                    if(CollectionUtils.isEmpty(params)){
                        params = new ArrayList<>();
                    }
                    List<String> reasonParam = new ArrayList<>();
                    for(String failedParam: params){
                        String translateParam = i18nService.getValueFromI18nByLanguage(failedParam, UserThreadLocalManager.getUserLanguage());
                        if(translateParam == null){
                            translateParam = "";
                        }
                        reasonParam.add(translateParam);
                    }
                    FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                    taskOrder.setPrepareFailedReason(ft.getMessage());
                }
            }
        }
        return taskOrders;
    }

    /**
     * 分页查询订单记录
     * @param param
     * @return
     */
    public PageResponseData<TaskOrderHistory> getTaskOrderHistory(TaskOrderSearchParam param) {
        Query query = param.buildQuery();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_PAGE_PAGESIZEPARAMERROR);
        }
        //每页条数
        pageable.setPageSize(param.getSize());
        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);

        //查询出一共的条数
        Long total = mongoTemplate.count(query, TaskOrderHistory.class);
        int totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
//        query.fields().include("taskId").include("customTaskCode").include("customName").include("customCode").include("vehicleType")
//                .include("currentVehicleCode").include("taskStatus").include("targetCellId").include("loadType").include("loads")
//                .include("errorReason").include("createdByUser").include("createTime").include("updatedByUser").include("updateTime")
        //查询
        List<TaskOrderHistory> list = mongoTemplate.find(query.with(pageable), TaskOrderHistory.class);
        Map<String,LoadType> allLoadType = loadService.getAllLoadType(param.getSiteId()).stream().collect(Collectors.toMap(LoadType::getCode, Function.identity(),(k1,k2)->k1));
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(param.getSiteId());
        for (TaskOrderHistory taskOrder : list){
            String loadType = taskOrder.getLoadType();
            if (loadType != null){
                LoadType type = allLoadType.get(loadType);
                if(type != null){
                    String typeName = i18nService.getValueFromI18nByLanguage(type.getName(), userLanguage);
                    taskOrder.setLoadTypeName(typeName);
                }
            }
            TaskOrder order = commonSiteMemory.getTaskOrderMap().get(taskOrder.getId());
            if(order != null){
                taskOrder.setPrepareFailedKey(order.getPrepareFailedKey());
                taskOrder.setPrepareFailedParams(order.getPrepareFailedParams());
                if(order.getPrepareFailedKey() != null){
                    String value = order.getPrepareFailedKey();
                    List<String> params = order.getPrepareFailedParams();
                    String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                    if(translateValue != null){
                        if(CollectionUtils.isEmpty(params)){
                            params = new ArrayList<>();
                        }
                        List<String> reasonParam = new ArrayList<>();
                        for(String failedParam: params){
                            String translateParam = i18nService.getValueFromI18nByLanguage(failedParam, UserThreadLocalManager.getUserLanguage());
                            if(translateParam == null){
                                translateParam = "";
                            }
                            reasonParam.add(translateParam);
                        }
                        FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                        taskOrder.setPrepareFailedReason(ft.getMessage());
                    }
                }
            }else {
                String value = taskOrder.getPrepareFailedKey();
                List<String> params = taskOrder.getPrepareFailedParams();
                String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
                if(translateValue != null){
                    if(CollectionUtils.isEmpty(params)){
                        params = new ArrayList<>();
                    }
                    List<String> reasonParam = new ArrayList<>();
                    for(String failedParam: params){
                        String translateParam = i18nService.getValueFromI18nByLanguage(failedParam, UserThreadLocalManager.getUserLanguage());
                        if(translateParam == null){
                            translateParam = "";
                        }
                        reasonParam.add(translateParam);
                    }
                    FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                    taskOrder.setPrepareFailedReason(ft.getMessage());
                }
            }
        }
        PageResponseData<TaskOrderHistory> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    public TaskOrder getTaskOrderHistory(String orderId){
        Optional<TaskOrderHistory> taskOrderHistory = taskOrderHistoryRepository.findById(orderId);
        return taskOrderHistory.map(t->Util.GSON.fromJson(Util.GSON.toJson(t),TaskOrder.class)).orElse(null);
    }

    /**
     *
     * @param taskOrderDTO
     */
    public void cancelTaskOrder(TaskOrderDTO taskOrderDTO){
        if(taskOrderDTO != null && taskOrderDTO.getSiteId() != null){
            Integer siteId = taskOrderDTO.getSiteId();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(!CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderIds())){
                for(String taskOrderId : taskOrderDTO.getTaskOrderIds()){
                    TaskOrder taskOrder = commonSiteMemory.getTaskOrderMap().get(taskOrderId);
                    if(taskOrder == null){
                        taskOrder = taskOrderRepository.findById(taskOrderId).orElse(null);
                    }
                    if(taskOrder == null){
                        continue;
                    }
                    if(TaskStatus.Finished.equals(taskOrder.getStatus()) || TaskStatus.Cancelled.equals(taskOrder.getStatus())){
                        continue;
                    }
                    taskOrder.setOperator(UserThreadLocalManager.getUserName());
                    taskOrder.setOperateTime(System.currentTimeMillis());
                    commonSiteMemory.cancelTaskOrder(taskOrderId);
                }
            }
            if(!CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderCodes())){
                List<TaskOrder> taskOrders = taskOrderRepository.getTaskOrdersByOrderCode(siteId,taskOrderDTO.getTaskOrderCodes());
                TaskOrderDTO cancelDTO = new TaskOrderDTO();
                cancelDTO.setSiteId(siteId);
                cancelDTO.setTaskOrderIds(taskOrders.stream().map(TaskOrder::getId).collect(Collectors.toList()));
                cancelTaskOrder(cancelDTO);
            }
        }
    }


    /**
     *
     * @param taskOrderDTO
     */
    public void changeOrderPriority(TaskOrderDTO taskOrderDTO){
        if(taskOrderDTO != null && taskOrderDTO.getSiteId() != null && taskOrderDTO.getPriority() != null){
            Integer siteId = taskOrderDTO.getSiteId();
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            if(!CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderIds())){
                for(String taskOrderId : taskOrderDTO.getTaskOrderIds()){
                    TaskOrder taskOrder = commonSiteMemory.getTaskOrderMap().get(taskOrderId);
                    if(taskOrder == null){
                        taskOrder = commonSiteMemory.getExecuteTaskOrder(taskOrderId);
                        if(taskOrder == null){
                            taskOrder = taskOrderRepository.findById(taskOrderId).orElse(null);
                        }
                    }
                    if(taskOrder == null){
                        continue;
                    }
                    if(TaskStatus.Finished.equals(taskOrder.getStatus()) || TaskStatus.Cancelled.equals(taskOrder.getStatus())){
                        continue;
                    }
                    taskOrder.setOperator(UserThreadLocalManager.getUserName());
                    taskOrder.setOperateTime(System.currentTimeMillis());
                    taskOrder.setPriority(taskOrderDTO.getPriority());
                    if(!CollectionUtils.isEmpty(taskOrder.getTaskIds())){
                        for(String taskId : taskOrder.getTaskIds()){
                            VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                            if(vehicleTask == null){
                                vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                            }
                            if(vehicleTask != null){
                                vehicleTask.setJobPriority(taskOrderDTO.getPriority());
                            }else{
                                StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
                                if(stationTask != null){
                                    stationTask.setPriority(taskOrderDTO.getPriority());
                                    if(!CollectionUtils.isEmpty(stationTask.getTaskIds())){
                                        for(String vehicleTaskId : stationTask.getTaskIds().values()){
                                            VehicleTask task = commonSiteMemory.getTaskFromPipelineByTaskId(vehicleTaskId);
                                            if(task == null){
                                                task = commonSiteMemory.getTaskFromExecute(vehicleTaskId);
                                            }
                                            if(task != null){
                                                task.setJobPriority(taskOrderDTO.getPriority());
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            if(!CollectionUtils.isEmpty(taskOrderDTO.getTaskOrderCodes())){
                List<TaskOrder> taskOrders = taskOrderRepository.getTaskOrdersByOrderCode(siteId,taskOrderDTO.getTaskOrderCodes());
                TaskOrderDTO orderDTO = new TaskOrderDTO();
                orderDTO.setSiteId(siteId);
                orderDTO.setTaskOrderIds(taskOrders.stream().map(TaskOrder::getId).collect(Collectors.toList()));
                changeOrderPriority(orderDTO);
            }
        }
    }

    /**
     * 获取订单详情
     * @param siteId
     * @param orderId
     * @return
     */
    public OrderDetailDTO getOrderDetailById(Integer siteId, String orderId){
        CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
        TaskOrder taskOrder = commonSiteMemory.getPrepareTaskOrderMap().get(orderId);
        if(taskOrder == null){
            taskOrder = commonSiteMemory.getTaskOrderMap().get(orderId);
            if(taskOrder == null){
                taskOrder = commonSiteMemory.getExecuteTaskOrder(orderId);
                if(taskOrder == null){
                    taskOrder = getTaskOrderById(orderId);
                    if(taskOrder == null){
                        taskOrder = getTaskOrderHistory(orderId);
                    }
                }
            }
        }
        if(taskOrder == null){
            return null;
        }
        String value = taskOrder.getPrepareFailedKey();
        List<String> params = taskOrder.getPrepareFailedParams();
        if(value != null){
            String translateValue = i18nService.getValueFromI18nByLanguage(value, UserThreadLocalManager.getUserLanguage());
            if(translateValue != null){
                if(CollectionUtils.isEmpty(params)){
                    params = new ArrayList<>();
                }
                List<String> reasonParam = new ArrayList<>();
                for(String failedParam: params){
                    String translateParam = i18nService.getValueFromI18nByLanguage(failedParam, UserThreadLocalManager.getUserLanguage());
                    if(translateParam == null){
                        translateParam = "";
                    }
                    reasonParam.add(translateParam);
                }
                FormattingTuple ft = MessageFormatter.arrayFormat(translateValue, reasonParam.toArray(new String[0]));
                taskOrder.setPrepareFailedReason(ft.getMessage());
            }
        }
        OrderDetailDTO paramDetail = commonSiteMemory.getOrderDetail(taskOrder.getId());
        OrderDetailDTO orderDetailDTO = new OrderDetailDTO();
        orderDetailDTO.setTaskOrderId(taskOrder.getId());
        orderDetailDTO.setTaskOrderCode(taskOrder.getOrderCode());
        orderDetailDTO.setTaskOrder(taskOrder);
        List<String> taskIds = taskOrder.getTaskIds();
        if(!CollectionUtils.isEmpty(taskIds)){
            Map<String, StationTask> stationTaskMap = new HashMap<>();
            Map<String, AppointResource> customTaskMap = new HashMap<>();
            Map<String, VehicleTask> vehicleTaskMap = new HashMap<>();
            for(String taskId : taskIds){
                StationTask stationTask = commonSiteMemory.getStationTaskMap().get(taskId);
                if(stationTask == null){
                    stationTask = stationService.getStationTaskHistory(taskId);
                    if(stationTask == null && paramDetail != null && paramDetail.getStationTaskMap() != null){
                        stationTask = paramDetail.getStationTaskMap().get(taskId);
                    }
                }
                if(stationTask != null){
                    stationTaskMap.put(taskId,stationTask);
                    continue;
                }
                VehicleTask vehicleTask = commonSiteMemory.getTaskFromPipelineByTaskId(taskId);
                if(vehicleTask == null){
                    vehicleTask = commonSiteMemory.getTaskFromExecute(taskId);
                    if(vehicleTask == null) {
                        vehicleTask = taskService.getTaskHistoryById(taskId);
                    }
                }
                if(vehicleTask != null){
                    vehicleTaskMap.put(taskId,vehicleTask);
                }else{
                    if(paramDetail != null && paramDetail.getCustomTaskMap() != null){
                        customTaskMap.put(taskId,paramDetail.getCustomTaskMap().get(taskId));
                    }
                }
            }
            orderDetailDTO.setCustomTaskMap(customTaskMap);
            orderDetailDTO.setStationTaskMap(stationTaskMap);
            orderDetailDTO.setVehicleTaskMap(vehicleTaskMap);
        }
        return orderDetailDTO;
    }

    public void saveOrderIntoDB(TaskOrder taskOrder){
        taskOrderRepository.save(taskOrder);
    }

//    public static void main(String[] args){
//        List<TaskOrder> taskOrders = new ArrayList<>();
//        String orderCode1 = "123123";
//        TaskOrder order1 = new TaskOrder();
//        order1.setOrderCode(orderCode1);
//        order1.setBatchNumber((long) 1);
//        order1.setArrivalSequence(1);
//        order1.setOrderEndTime((long) 1775739487);
//        taskOrders.add(order1);
//
//
//        TaskOrder order2 = new TaskOrder();
//        order2.setOrderCode(orderCode1);
//        order2.setBatchNumber((long) 2);
//        order2.setArrivalSequence(1);
//        order2.setOrderEndTime((long) 1775739487);
//        taskOrders.add(order2);
//
//        TaskOrder order3 = new TaskOrder();
//        order3.setOrderCode(orderCode1);
//        order3.setBatchNumber((long) 2);
//        order3.setArrivalSequence(1);
//        order3.setOrderEndTime((long) 1705739487);
//        taskOrders.add(order3);
//
//        TaskOrder order4 = new TaskOrder();
//        order4.setOrderCode(orderCode1);
//        order4.setBatchNumber((long) 1);
//        order4.setArrivalSequence(2);
//        order4.setOrderEndTime((long) 1775739487);
//        taskOrders.add(order4);
//
//        TaskOrder order5 = new TaskOrder();
//        order5.setOrderCode("orderCode1");
//        order5.setBatchNumber((long) 1);
//        order5.setArrivalSequence(2);
//        order5.setOrderEndTime((long) 1775739487);
//        taskOrders.add(order5);
//
//        TaskOrder order6 = new TaskOrder();
//        order6.setOrderCode("orderCode2");
//        order6.setBatchNumber((long) 1);
//        order6.setArrivalSequence(2);
//        order6.setOrderEndTime((long) 1875739487);
//        order6.setPriority(12);
//        taskOrders.add(order6);
//
//        TaskOrderService taskOrderService = new TaskOrderService();
//        taskOrders = taskOrderService.sortTaskOrder(1,taskOrders);
//        System.out.println("111");
//    }
}
