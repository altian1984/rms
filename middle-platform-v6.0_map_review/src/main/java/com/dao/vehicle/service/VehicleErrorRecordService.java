package com.dao.vehicle.service;

import com.alibaba.excel.metadata.BaseRowModel;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.dao.common.*;
import com.google.common.collect.Lists;
import com.dao.entity.vehicle.VehicleType;
import com.dao.translate.MessageConstant;
import com.dao.vehicle.dto.VehicleErrorRecordDTO;
import com.dao.vehicle.dto.VehicleErrorRecordExcelDTO;
import com.dao.vehicle.entity.VehicleErrorRecordSearchParam;
import com.dao.vehicle.entity.VehicleErrorType;
import com.dao.vehicle.entity.VehicleErrorRecord;
import com.dao.vehicle.repository.VehicleErrorRecordRepository;
import com.dao.entity.error.ErrorDefinition;
import com.dao.common.error.ErrorDefinitionService;
import com.dao.common.exception.RMSException;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.task.entity.VehicleTask;
import com.dao.translate.I18nService;
import com.dao.util.DateUtil;
import com.dao.util.ExcelUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.helpers.FormattingTuple;
import org.slf4j.helpers.MessageFormatter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import javax.servlet.http.HttpServletResponse;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Created by Theo Zhang on 2019/2/12.
 */
@Slf4j
@Service
public class VehicleErrorRecordService {

    @Autowired
    private VehicleErrorRecordRepository vehicleErrorRecordRepository;

    @Autowired
    private ErrorDefinitionService errorDefinitionService;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private I18nService i18nService;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;
    /**
     * 记录小车错误记录
     * 1.首先判断是软件错误还是硬件错误
     * 2.软件错误：相同数据累计加1
     * 3.硬件错误：判断当前错误是否是未解除（0：未解除，1：已解除），是累计加1，如果是已解除，将之前的未解除记录更改为已解除，后续继续收到已解除记录，不累计
     *
     * @param siteId
     * @param vehicleCode
     * @param taskId
     * @param errorCode
     * @param errorStatus
     * @param step
     * @param vehicleErrorType
     * @param errorName
     * @param errorContent
     * @return
     */
    public VehicleErrorRecord recordError(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String errorCode, Integer errorStatus, Map<String,String> errData, Integer step, VehicleErrorType vehicleErrorType, String errorName, String errorContent, Object... detailParam) {
        //判断taskId是否是这种情况 5d53ac1c4732da037319f3a4-0
        if (!StringUtils.isEmpty(taskId)) {
            String[] taskIdArray = taskId.split(PropertyKey.HYPHEN);
            if (taskIdArray.length == 2) {
                taskId = taskIdArray[0];
                step = Integer.valueOf(taskIdArray[1]);
            }
        }
        if (VehicleErrorType.HARDWARE_ERROR.equals(vehicleErrorType)) {
                return saveVehicleErrorRecord(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, errorCode, errorStatus, errData, step, vehicleErrorType, errorName, errorContent, detailParam);
        } else if (VehicleErrorType.SOFTWARE_ERR0R.equals(vehicleErrorType)) {
            return saveVehicleErrorRecord(siteId, vehicleCode, vehicleType, vehicleModel, locationId, taskId, errorCode, errorStatus, errData, step, vehicleErrorType, errorName, errorContent, detailParam);
        }
        return null;
    }

    public VehicleErrorRecord saveVehicleErrorRecord(Integer siteId, String vehicleCode, String vehicleType, String vehicleModel, String locationId, String taskId, String errorCode, Integer errorStatus, Map<String,String> errData, Integer step, VehicleErrorType vehicleErrorType, String errorName, String errorContent, Object... detailParams) {
        VehicleErrorRecord newVehicleErrorRecord = createNewVehicleErrorRecord(siteId, vehicleCode, vehicleType, vehicleModel,locationId,taskId, errorCode, errorStatus, errData, step, vehicleErrorType, errorName, errorContent, detailParams);
        ErrorDefinition errorDefinition = errorDefinitionService.getErrorDefinitionIgnoreCase(errorCode, vehicleType);
        if (errorDefinition != null) {
            newVehicleErrorRecord.setLevel(errorDefinition.getLevel());
            newVehicleErrorRecord.setErrorName(errorDefinition.getErrorName());
        }
        newVehicleErrorRecord.setUpdatedByUser(UserThreadLocalManager.getUserName());
        newVehicleErrorRecord.setUpdateTime(LocalDateTime.now());
        return vehicleErrorRecordRepository.save(newVehicleErrorRecord);
    }

    public VehicleErrorRecord createNewVehicleErrorRecord(Integer siteId, String vehicleCode,String vehicleType,String vehicleModel, String locationId, String taskId, String errorCode, Integer errorStatus, Map<String,String> errData, Integer step, VehicleErrorType vehicleErrorType, String errorName, String errorContent, Object... detailParam) {
        VehicleErrorRecord vehicleErrorRecord = new VehicleErrorRecord();
        vehicleErrorRecord.setSiteId(siteId);
        vehicleErrorRecord.setVehicleCode(vehicleCode);
        vehicleErrorRecord.setVehicleType(vehicleType);
        vehicleErrorRecord.setVehicleModel(vehicleModel);
        vehicleErrorRecord.setTaskId(taskId);
        vehicleErrorRecord.setErrorName(errorName);
        vehicleErrorRecord.setErrorContent(errorContent);
        vehicleErrorRecord.setErrorCode(errorCode);
        vehicleErrorRecord.setErrorStatus(errorStatus);
        vehicleErrorRecord.setErrorData(errData);
        vehicleErrorRecord.setStep(step);
        vehicleErrorRecord.setLocationId(locationId);
        vehicleErrorRecord.setVehicleErrorType(vehicleErrorType);
        vehicleErrorRecord.setDetailParams(detailParam);
        return vehicleErrorRecord;
    }

    public List<VehicleErrorRecord> getVehicleErrorRecord(Integer siteId, String vehicleCode, String taskId, String errorCode, Integer errorStatus, Map<String,String> errData, VehicleErrorType vehicleErrorType, Integer step, String errorName, String errorContent, Object... detailParams) {
        Query query = new Query();
        Criteria criteria = new Criteria();
        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        } else {
            criteria.and("siteId").is(siteId);
        }
        if (!StringUtils.isEmpty(vehicleCode)) {
            criteria.and("vehicleCode").is(vehicleCode);
        }
        if (!StringUtils.isEmpty(taskId)) {
            criteria.and("taskId").is(taskId);
        }
        if (!StringUtils.isEmpty(errorContent)) {
            criteria.and("errorContent").is(errorContent);
        }
        if (!StringUtils.isEmpty(errorCode)) {
            criteria.and("errorCode").is(errorCode);
        }
//        if (!StringUtils.isEmpty(errorName)) {
//            criteria.and("errorName").is(errorName);
//        }
        if (errorStatus != null) {
            criteria.and("errorStatus").is(errorStatus);
        }
        if (step != null) {
            criteria.and("step").is(step);
        }
        if (errData != null) {
            criteria.and("errData").is(errData);
        }
        if (vehicleErrorType != null) {
            criteria.and("vehicleErrorType").is(vehicleErrorType);
        }
        List<Sort.Order> orders = new ArrayList<Sort.Order>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "createTime"));
        Sort sort = Sort.by(orders);
        query.with(sort);
        query.addCriteria(criteria);
        List<VehicleErrorRecord> vehicleErrorRecords = mongoTemplate.find(query, VehicleErrorRecord.class);
        return vehicleErrorRecords;
    }

    public PageResponseData<VehicleErrorRecordDTO> getVehicleErrorRecordPageData(VehicleErrorRecordSearchParam param) throws Exception {
        if(param.getSiteId() == null){
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        }

        Query query = param.buildQuery();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(param.getCurrent());
        if (!param.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_PAGE_PAGESIZEPARAMERROR);
        }
        //每页条数
        pageable.setPageSize(param.getSize());

        //查询出一共的条数
        Long total = mongoTemplate.count(query, VehicleErrorRecord.class);


        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);
        //查询
        List<VehicleErrorRecord> list = mongoTemplate.find(query.with(pageable), VehicleErrorRecord.class);
        list = this.processVehicleErrorRecordByI18N(list);
        List<VehicleErrorRecordDTO> dtos = new ArrayList<>();
        Map<String, VehicleType> vehicleTypeMap = commonSiteMemoryManager.getAllVehicleType(param.getSiteId());
        String userLanguage = UserThreadLocalManager.getUserLanguage();
        for(VehicleErrorRecord vehicleErrorRecord : list){
            for (VehicleType vehicleType : vehicleTypeMap.values()){
                if (vehicleType.getCode().equals(vehicleErrorRecord.getVehicleType())){
                    String value = i18nService.getValueFromI18nByLanguage(vehicleType.getKey(), userLanguage);
                    vehicleErrorRecord.setVehicleTypeName(value);
                    break;
                }
            }
            dtos.add(VehicleErrorRecordDTO.parseDTO(vehicleErrorRecord));
        }
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        PageResponseData<VehicleErrorRecordDTO> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(dtos, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    /**
     * 故障信息导出成excel
     * @param param
     */
    public void getVehicleErrorRecordExcel(HttpServletResponse httpResponse, VehicleErrorRecordSearchParam param, Integer siteId) {
        String vehicleCode = param.getVehicleCode();
        String vehicleModel = param.getVehicleModel();
        String taskId = param.getTaskId();
        param.setSiteId(siteId);
        if(param.getType() == null || !"All".equals(param.getType())){
            if(StringUtils.isNotEmpty(vehicleCode) && !StringUtils.isEmpty(taskId)){
                Query query = new Query();
                Criteria criteria = new Criteria();
                criteria.and("siteId").is(siteId).and("currentVehicleCode").is(vehicleCode);
                List<Sort.Order> orders = new ArrayList<>();
                orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
                Sort sort = Sort.by(orders);
                query.addCriteria(criteria).with(sort).limit(1);
                VehicleTask old = mongoTemplate.findOne(query, VehicleTask.class);
                LocalDateTime time = null;
                if(old != null){
//                    CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
//                    taskId = commonSiteMemory.getVehicleCurrentTaskId(vehicleCode,adapterType);
                    if(taskId == null){
                        time = old.getUpdateTime();
                    }else if(old.getTaskId().equals(taskId)){
                        time = old.getCreateTime();
                    }
                }
                param.setTaskId(taskId);
                param.setCreateTimeStart(time);
            }
        }

        Query query = param.buildQuery();
        List<VehicleErrorRecord> vehicleErrorRecords = mongoTemplate.find(query, VehicleErrorRecord.class);
        vehicleErrorRecords = this.processVehicleErrorRecordByI18N(vehicleErrorRecords);
        List<VehicleErrorRecordExcelDTO> vehicleErrorRecordExcelDTOS = this.vehicleErrorRecordToExcel(vehicleErrorRecords, param.getHeader());
        //生成sheet
        Map<String,List<? extends BaseRowModel>> excelDTOMap = new LinkedHashMap<>();

        String userLanguage = UserThreadLocalManager.getUserLanguage();
        String errorInfo = i18nService.getValueFromI18nByLanguage("wcs.vehicleErrorDefinition.excelName", userLanguage);
        excelDTOMap.put(errorInfo, vehicleErrorRecordExcelDTOS);
        //生成Excel
        EasyExcelParam easyExcelParam = new EasyExcelParam();
        String name = this.getExcelName(errorInfo);
        easyExcelParam.setExcelName(name);
        easyExcelParam.setData(excelDTOMap);
        easyExcelParam.setDataModelClazz(VehicleErrorRecordExcelDTO.class);
        //生成head
        List<List<String>> headTitles = Lists.newArrayList();
        Map<String, String> header = param.getHeader();
        headTitles.add(Lists.newArrayList("小车ID"));
        headTitles.add(Lists.newArrayList("最近上报"));
        headTitles.add(Lists.newArrayList("首发时间"));
        headTitles.add(Lists.newArrayList("故障名称"));
        headTitles.add(Lists.newArrayList("故障内容"));
        headTitles.add(Lists.newArrayList("任务ID"));
        headTitles.add(Lists.newArrayList("步骤"));
//        headTitles.add(Lists.newArrayList(header.get("errData")));
        headTitles.add(Lists.newArrayList("合计"));
        ExcelUtil.exportExcel(httpResponse,easyExcelParam, ExcelTypeEnum.XLS, headTitles);
    }

    /**
     * 将错误信息转成excel实体类
     * @param vehicleErrorRecords
     * @return
     */
    private List<VehicleErrorRecordExcelDTO> vehicleErrorRecordToExcel(List<VehicleErrorRecord> vehicleErrorRecords, Map<String,String> header){
        List<VehicleErrorRecordExcelDTO> vehicleErrorRecordExcelDTOS = new ArrayList<>();
        VehicleErrorRecordExcelDTO vehicleErrorRecordExcelDTO;
        for(VehicleErrorRecord vehicleErrorRecord : vehicleErrorRecords){
            vehicleErrorRecordExcelDTO = new VehicleErrorRecordExcelDTO();
            vehicleErrorRecordExcelDTO.setVehicleCode(vehicleErrorRecord.getVehicleCode());
            vehicleErrorRecordExcelDTO.setErrorCode(vehicleErrorRecord.getErrorName()+"（"+vehicleErrorRecord.getErrorCode()+"）");
            vehicleErrorRecordExcelDTO.setCount(vehicleErrorRecord.getCount());
            vehicleErrorRecordExcelDTO.setErrorContent(vehicleErrorRecord.getErrorContent());
            vehicleErrorRecordExcelDTO.setStep(vehicleErrorRecord.getStep());
            vehicleErrorRecordExcelDTO.setTaskId(vehicleErrorRecord.getTaskId());
            vehicleErrorRecordExcelDTO.setCreateTime(vehicleErrorRecord.getCreateTime().toString());
            vehicleErrorRecordExcelDTO.setLastTime(vehicleErrorRecord.getUpdateTime().toString());

            vehicleErrorRecordExcelDTOS.add(vehicleErrorRecordExcelDTO);
        }
        return vehicleErrorRecordExcelDTOS;
    }

    /**
     * 设置excel名称
     * @return
     */
    private String getExcelName(String excelName){
        Date dateTime = new Date();
        String date= DateUtil.formatDate(dateTime,"yyyy-MM-dd");
        String hour = DateUtil.formatDate(dateTime, "HH");
        String minute = DateUtil.formatDate(dateTime, "mm");
        String second = DateUtil.formatDate(dateTime, "ss");
        return excelName + date+"_"+hour+"_"+minute+"_"+second;
    }

    /**
     * 通过I18N翻译值
     *
     * @param vehicleErrorRecordDTOList
     * @return
     */
    public List<VehicleErrorRecord> processVehicleErrorRecordByI18N(List<VehicleErrorRecord> vehicleErrorRecordDTOList) {
        if (CollectionUtils.isEmpty(vehicleErrorRecordDTOList)) {
            return new ArrayList<>(1);
        }
        List<String> keyStrings = new ArrayList<>();
        for (VehicleErrorRecord vehicleErrorRecordDTO : vehicleErrorRecordDTOList) {
            keyStrings.add(vehicleErrorRecordDTO.getErrorName());
            keyStrings.add(vehicleErrorRecordDTO.getErrorContent());
        }
        Map<String, String> values = i18nService.batchGetValueFromI18N(keyStrings, null);
        String detailValue;
        String titleValue;
        for (VehicleErrorRecord vehicleErrorRecordDTO : vehicleErrorRecordDTOList) {
            titleValue = values.get(vehicleErrorRecordDTO.getErrorName());
            if (StringUtils.isNotEmpty(titleValue)) {
                vehicleErrorRecordDTO.setErrorName(titleValue);
            }
            detailValue = values.get(vehicleErrorRecordDTO.getErrorContent());
            if (StringUtils.isNotEmpty(detailValue)) {
                FormattingTuple ft = MessageFormatter.arrayFormat(detailValue, vehicleErrorRecordDTO.getDetailParams());
                detailValue = ft.getMessage();
                vehicleErrorRecordDTO.setErrorContent(detailValue);
            }
        }
        return vehicleErrorRecordDTOList;
    }
}
