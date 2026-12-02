package com.dao.statistic.service;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.statistic.dto.ReportFormParamDTO;
import com.dao.statistic.entity.ReportFormConstant;
import com.dao.translate.MessageConstant;
import com.dao.util.DatePatternEnum;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.aggregation.AggregationOperation;
import org.springframework.data.mongodb.core.aggregation.AggregationResults;
import org.springframework.data.mongodb.core.aggregation.Fields;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.*;

/**
 * @author wangrifeng
 * @date 2019/07/03
 */
@Service
@Slf4j
public class ReportFormService {

    @Autowired
    private MongoTemplate mongoTemplate;

//    @Autowired
//    private FormTemplateRepository formTemplateRepository;
//
//    @Autowired
//    private I18nService i18nService;
//
//
//    /**
//     * 保存或更改报表样式
//     *
//     * @param formTemplateParamDTO 报表样式的名字
//     */
//    public void saveFormTemplate(FormTemplateParamDTO formTemplateParamDTO) {
//        String id = formTemplateParamDTO.getId();
//        String name = formTemplateParamDTO.getName();
//        Integer siteId = formTemplateParamDTO.getSiteId();
//        List<LegendTemplateDTO> details = formTemplateParamDTO.getDetails();
//
//        User user = UserThreadLocalManager.getUser();
//        FormTemplateDO formTemplateDO;
//        if (StringUtils.isEmpty(id)){
//            if (StringUtils.isEmpty(name)) {
//                throw new WCSException(ResultCode.FAILED.getCode(), "wcs.wcsException.reportForm.templateNameIsEmpty");
//            }
//            formTemplateDO = new FormTemplateDO();
//            formTemplateDO.setUserId(user.getId());
//            formTemplateDO.setCreateTime(LocalDateTime.now());
//            formTemplateDO.setUpdatedByUser(UserThreadLocalManager.getUserName());
//            formTemplateDO.setUpdateTime(LocalDateTime.now());
//        }else {
//            formTemplateDO = formTemplateRepository.getById(id);
//            formTemplateDO.setUpdatedByUser(UserThreadLocalManager.getUserName());
//            formTemplateDO.setUpdateTime(LocalDateTime.now());
//        }
//
//        if (!StringUtils.isEmpty(siteId)){
//            formTemplateDO.setSiteId(siteId);
//        }
//
//        if (!StringUtils.isEmpty(name)){
//            formTemplateDO.setName(name);
//        }
//
//        if (details!=null){
//            formTemplateDO.setDetails(details);
//        }
//
//        formTemplateDO.setRobotType(formTemplateParamDTO.getRobotType());
//        formTemplateRepository.save(formTemplateDO);
//    }
//
//    /**
//     * 根据用户获取报表模板
//     *
//     * @return 报表模板的名称和Id
//     */
//    public List<FormTemplateDO> getFormTemplateByUserId(Integer siteId) {
//        User user = UserThreadLocalManager.getUser();
//        String userId = user.getId();
////        return formTemplateRepository.getAllByUserIdAndsiteId(siteId, userId);
//        return formTemplateRepository.getAllByUserIdAndsiteId(siteId);
//    }
//
//    /**
//     * 根据siteId和RobotType查询
//     * @param siteId
//     * @param robotType
//     * @return
//     */
//    public List<FormTemplateDO> getFormTemplateBysiteIdAndRoobotType(Integer siteId,RobotType robotType){
//        return formTemplateRepository.getAllBysiteIdAndRobotType(siteId, robotType);
//    }
//
//    /**
//     * 根据id获取报表模板的详情
//     *
//     * @param siteId 区域的id
//     * @param id        模板的id
//     * @return 报表模板
//     */
//    public FormTemplateDO getFormTemplateById(Integer siteId, String id) {
//        return formTemplateRepository.getBysiteIdAndId(siteId, id);
//    }
//
//    /**
//     * 根据id来删除报表模板
//     *
//     * @param siteId 区域的id
//     * @param id        模板的id
//     */
//    public void deleteFormTemplateById(Integer siteId, String id) {
//        formTemplateRepository.removeBysiteIdAndId(siteId, id);
//    }

    /**
     * 获取agv错误报告的报表数据
     *
     * @param reportFormParamDTO 参数列表 AgvErrorRecord
     * @return 错误报告的报表数据
     */
    public List<Map> getAgvErrorFormData(ReportFormParamDTO reportFormParamDTO, Class<?> clazz) {
        List<AggregationOperation> aggregationOperationList = new ArrayList<>();
        Criteria notNullCriteria = Criteria.where("errorCode").ne(null);
        aggregationOperationList.add(Aggregation.match(notNullCriteria));
//        aggregationOperationList.add(Aggregation.lookup("CoordinatorErrorDefinition", "errorCode", "errorCode", "CoordinatorErrorDefinition"));
//        aggregationOperationList.add(Aggregation.unwind("CoordinatorErrorDefinition"));
//        List<String> interFilters = new ArrayList<>(Arrays.asList("CoordinatorErrorDefinition.level"));
        List<String> interFilters = new ArrayList<>(Arrays.asList("level"));
//        Map<String, String> leagueTableFilters = new HashMap<>(10);
//        leagueTableFilters.put("level", ReportFormConstant.ERROR_LEVEL);
        return this.getReportFormDate(reportFormParamDTO, "createTime", clazz, aggregationOperationList, interFilters, null);
    }

    /**
     * 获取task的报表数据
     * @param reportFormParamDTO 参数列表 AGVTask
     * @return task的报表数据
     */
    public List<Map> getTaskFormData(ReportFormParamDTO reportFormParamDTO, Class<?> clazz, String dateName, List<String> intFilters) {
        if (StringUtils.isEmpty(dateName)){
            dateName = "createTime";
        }
        return this.getReportFormDate(reportFormParamDTO, dateName, clazz, null, intFilters, null);
    }

    /**
     * 获取agv偏移角度的错误数据
     * @param reportFormParamDTO 参数列表 AGVTrace
     * @return agv偏移角度的错误数据
     */
    public List<Map> getCellThetaFormData(ReportFormParamDTO reportFormParamDTO,Class<?> clazz) {
        String dateName = "date";
        String offsetTheta="offsetTheta";
        List<Map<String, List<String>>> filters = reportFormParamDTO.getFilters();
        List<String> xyOffsetList = null;
        List<String> cellThetaList = null;
        Iterator<Map<String, List<String>>> mapIterator = filters.iterator();
        while (mapIterator.hasNext()){
            Map<String, List<String>> filter = mapIterator.next();
            //判断过滤条件是否包含偏移量
            if (filter.containsKey(ReportFormConstant.XY_OFFSET)){
                xyOffsetList = filter.get(ReportFormConstant.XY_OFFSET);
                mapIterator.remove();
            }
            if (filter.containsKey(offsetTheta)){
                cellThetaList=filter.get(offsetTheta);
                mapIterator.remove();
            }
        }

        Criteria cellThetaCriteria =null;
        if (!CollectionUtils.isEmpty(cellThetaList)){
            cellThetaCriteria = new Criteria();
            Criteria[] criteriaArrays = new Criteria[cellThetaList.size()];
            for (int i = 0; i < cellThetaList.size(); i++) {
                String s = cellThetaList.get(i);
                Float startNum = Float.valueOf(s);
                Float endNum=ReportFormConstant.CELL_THETA_GRADE.get(startNum);
                criteriaArrays[i]=new Criteria().andOperator(Criteria.where(offsetTheta).gte(startNum), Criteria.where(offsetTheta).lt(endNum));
            }
            cellThetaCriteria.orOperator(criteriaArrays);
        }

        if (!CollectionUtils.isEmpty(xyOffsetList)){
            Criteria offSetCriteria = new Criteria();
            Criteria[] criteriaArrays = new Criteria[xyOffsetList.size()];
            for (int i = 0; i < xyOffsetList.size(); i++) {
                String s = xyOffsetList.get(i);
                Float startNum = Float.valueOf(s);
                Float endNum=ReportFormConstant.CELL_OFFSET_GRADE.get(startNum);
                Float startOffset = startNum * startNum;
                Float endOffset = endNum * endNum;
                criteriaArrays[i]=new Criteria().andOperator(Criteria.where(ReportFormConstant.XY_OFFSET).gte(startOffset), Criteria.where(ReportFormConstant.XY_OFFSET).lt(endOffset));
            }
            offSetCriteria.orOperator(criteriaArrays);

            List<String> dimensionality = reportFormParamDTO.getDimensionality();
            String datePattern = reportFormParamDTO.getDatePattern();

            //获取需要的时间格式
            String dateFormatString = this.getDateFormatString(datePattern, dateName);

            //将siteId与时间作为固定的匹配条件
            Criteria mustCriteria = this.getMustCriteria(reportFormParamDTO,dateName);

            //拼装选择的筛选条件
            Criteria chooseCriteria = this.filterToCriteria(filters, null,null);

            //拼装维度值作为值的筛选条件
            Fields fields = this.getProjectFields(dimensionality);
            fields.and("cellX");
            fields.and("cellY");

            //拼装聚合函数条件
            List<AggregationOperation> aggregationOperations = new ArrayList<>();
            aggregationOperations.add(Aggregation.match(mustCriteria));
            if (chooseCriteria != null) {
                aggregationOperations.add(Aggregation.match(chooseCriteria));
            }
            if (cellThetaCriteria!=null){
                aggregationOperations.add(Aggregation.match(cellThetaCriteria));
            }
            aggregationOperations.add(Aggregation.project(fields).andExpression(dateFormatString).as(dateName).
                    andExpression("cellX * cellX + cellY * cellY").as(ReportFormConstant.XY_OFFSET));
            aggregationOperations.add(Aggregation.match(offSetCriteria));
            List<Map> dateList = this.getAggregationGroup(dimensionality, aggregationOperations, clazz);
            //处理查询到的结果
            return this.resultManage(dateList,dimensionality,null);

        }else {
            List<AggregationOperation> aggregationOperationList = new ArrayList<>();
            if (cellThetaCriteria ==null){
                Criteria notNullCriteria = Criteria.where("cellTheta").ne(null);
                aggregationOperationList.add(Aggregation.match(notNullCriteria));
            }else {
                aggregationOperationList.add(Aggregation.match(cellThetaCriteria));
            }
            return this.getReportFormDate(reportFormParamDTO, dateName, clazz, aggregationOperationList, null, null);
        }
    }

    /**
     * 获取agv丢失地址码的错误数据
     *
     * @param reportFormParamDTO 参数列表 AgvErrorRecord
     * @return agv丢失地址码的错误数据
     */
    public List<Map> getAgvMissCodeFormData(ReportFormParamDTO reportFormParamDTO,Class<?> clazz) {
        List<String> errorCodeList = new ArrayList<>(Arrays.asList("2000", "2001", "2002", "2003", "2004"));
        Map<String, List<String>> errorCodeMap = new HashMap<>(10);
        errorCodeMap.put("errorCode", errorCodeList);
        reportFormParamDTO.getFilters().add(errorCodeMap);
        List<AggregationOperation> aggregationOperationList = new ArrayList<>();
        Criteria notNullCriteria = Criteria.where("preData").ne(null);
        aggregationOperationList.add(Aggregation.match(notNullCriteria));
        return this.getReportFormDate(reportFormParamDTO, "createTime",clazz, aggregationOperationList, null, null);
    }

    /**
     * 根据参数查询报表用数据
     *
     * @param reportFormParamDTO       参数列表
     * @param dateName                 时间类型的名称
     * @param clazz                    要查询的类型
     * @param aggregationOperationList 查询前需要传入的聚合函数
     * @param interFilters             需要转换为int类型的字段
     * @param leagueTableFilters       查询结果中需要重命名的字段名
     * @return 所需的报表数据
     */
    private List<Map> getReportFormDate(ReportFormParamDTO reportFormParamDTO, String dateName, Class<?> clazz,
                                        List<AggregationOperation> aggregationOperationList, List<String> interFilters,
                                        Map<String, String> leagueTableFilters) {
        List<String> dimensionality = reportFormParamDTO.getDimensionality();
        List<Map<String, List<String>>> filters = reportFormParamDTO.getFilters();
        String datePattern = reportFormParamDTO.getDatePattern();

        //获取需要的时间格式
        String dateFormatString = this.getDateFormatString(datePattern, dateName);

        //将siteId与时间作为固定的匹配条件
        Criteria mustCriteria = this.getMustCriteria(reportFormParamDTO,dateName);

        //拼装选择的筛选条件
        Criteria chooseCriteria = this.filterToCriteria(filters, interFilters,null);

        //拼装维度值作为值的筛选条件
        Fields fields = this.getProjectFields(dimensionality);

        //拼装聚合函数条件
        List<AggregationOperation> aggregationOperations = new ArrayList<>();
        aggregationOperations.add(Aggregation.match(mustCriteria));
        if (!CollectionUtils.isEmpty(aggregationOperationList)) {
            aggregationOperations.addAll(aggregationOperationList);
        }
        if (chooseCriteria != null) {
            aggregationOperations.add(Aggregation.match(chooseCriteria));
        }
        aggregationOperations.add(Aggregation.project(fields).andExpression(dateFormatString).as(dateName));

        List<Map> dateList = this.getAggregationGroup(dimensionality, aggregationOperations, clazz);
        //处理查询到的结果
        return this.resultManage(dateList,dimensionality,leagueTableFilters);
    }

    /**
     * 进行分组查询
     * @param dimensionality 维度值
     * @param aggregationOperationList 聚合函数
     * @param clazz 类型
     * @return 分组查询结果
     */
    private  List<Map> getAggregationGroup(List<String> dimensionality,List<AggregationOperation> aggregationOperationList,Class<?> clazz){

        //拼装维度值作为分组条件
        Fields groupFields = this.getGroupFields(dimensionality);

        List<AggregationOperation> aggregationOperations = new ArrayList<>();
        if (!CollectionUtils.isEmpty(aggregationOperationList)){
            aggregationOperations.addAll(aggregationOperationList);
        }
        aggregationOperations.add(Aggregation.group(groupFields).count().as(ReportFormConstant.COUNT_NAME));
        Aggregation aggregation = Aggregation.newAggregation(aggregationOperations);

        //获取查询结果
        AggregationResults<Map> results = mongoTemplate.aggregate(aggregation, clazz, Map.class);
        return results.getMappedResults();

    }

    /**
     * 获取查询需要的时间格式
     * @param datePattern 时间类型格式
     * @param dateName 时间类型名称
     * @return 查询需要的时间格式
     */
    private String getDateFormatString(String datePattern,String dateName){

        //转换时间格式
        String formatPattern = "%Y-%m-%d";
        if (DatePatternEnum.MONTH.getCode().equals(datePattern)) {
            formatPattern = "%Y-%m";
        } else if (DatePatternEnum.YEAR.getCode().equals(datePattern)) {
            formatPattern = "%Y";
        } else if (DatePatternEnum.HOUR.getCode().equals(datePattern)){
            formatPattern = "%Y-%m-%d %H";
        }
        return "{ $dateToString: {date: '$" + dateName + "',format: '" + formatPattern + "'}}";
    }

    /**
     * 拼装维度值做为查询时必须获取的列
     * @param dimensionality 维度值
     * @return 拼装后的字段
     */
    private Fields getProjectFields(List<String> dimensionality){
        Fields fields = Fields.fields(this.replaceUnderLine(dimensionality.get(0)));
        if (dimensionality.size() > 1) {
            for (int i = 1; i < dimensionality.size(); i++) {
                fields = fields.and(this.replaceUnderLine(dimensionality.get(i)));
            }
        }
        return fields;
    }

    /**
     * 拼装维度值作为分组字段
     * @param dimensionality 维度值
     * @return 拼装后的分组字段
     */
    private Fields getGroupFields(List<String> dimensionality){
        Fields groupFields = Fields.fields(this.subUnderLine(dimensionality.get(0)));
        if (dimensionality.size() > 1) {
            for (int i = 1; i < dimensionality.size(); i++) {
                groupFields = groupFields.and(this.subUnderLine(dimensionality.get(i)));
            }
        }
        return groupFields;
    }

    /**
     * 对必须参数进行校验,并生成查询参数
     * @param reportFormParamDTO 参数列表
     * @param dateName 时间字段的名称
     * @return 查询参数
     */
    private Criteria getMustCriteria(ReportFormParamDTO reportFormParamDTO,String dateName){
        Integer siteId = reportFormParamDTO.getSiteId();
        LocalDateTime startDate = reportFormParamDTO.getStartDate();
        LocalDateTime endDate= reportFormParamDTO.getEndDate();
        List<String> dimensionality = reportFormParamDTO.getDimensionality();

        //参数校验
        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        }
        if (startDate == null || endDate == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.reportForm.timeIsEmpty");
        }
        if (CollectionUtils.isEmpty(dimensionality)) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.reportForm.dimensionalityIsEmpty");
        }

        //将siteId与时间作为固定的匹配条件
        Criteria mustCriteria = Criteria.where("siteId").is(siteId);
        mustCriteria.andOperator(Criteria.where(dateName).gte(startDate), Criteria.where(dateName).lte(endDate));

        return mustCriteria;
    }

    /**
     * 将选择的过滤参数列表转换为查询参数,可创建新的或传入后进行拼接
     * @param filters 过滤参数列表
     * @param interFilters 需转换为int类型的参数
     * @return 返回的查询参数
     */
    private Criteria filterToCriteria(List<Map<String, List<String>>> filters, List<String> interFilters, Criteria chooseCriteria) {
        if (!CollectionUtils.isEmpty(filters)) {
            if (chooseCriteria==null){
                chooseCriteria = new Criteria();
            }
            boolean isContainInt = !CollectionUtils.isEmpty(interFilters);
            for (Map<String, List<String>> filterMap : filters) {
                Set<String> filterNameSet = filterMap.keySet();
                //判断参数的类型并进行对应处理
                for (String filterName : filterNameSet) {
                    List<String> filterValues = filterMap.get(filterName);
                    if (CollectionUtils.isEmpty(filterValues)){
                        continue;
                    }
                    if (!CollectionUtils.isEmpty(filterValues)) {
                        filterName = this.replaceUnderLine(filterName);
                        if (isContainInt) {
                            if (interFilters.contains(filterName)) {
                                List<Integer> integerList = new ArrayList<>();
                                for (String filterValue : filterValues) {
                                    Integer integer = Integer.parseInt(filterValue);
                                    integerList.add(integer);
                                }
                                chooseCriteria.and(filterName).in(integerList);
                            } else {
                                chooseCriteria.and(filterName).in(filterValues);
                            }
                        } else {
                            chooseCriteria.and(filterName).in(filterValues);
                        }
                    }
                }
            }
        }
        return chooseCriteria;
    }

    /**
     * 对查询到的结果进行处理
     * @param dateList 查询到的结果
     * @param dimensionality 维度值列表
     * @param leagueTableFilters 需要进行重命名的列
     * @return 处理后返回的结果
     */
    private List<Map> resultManage(List<Map> dateList,List<String> dimensionality, Map<String, String> leagueTableFilters){
        if (dimensionality.size() == 1) {
            for (Map map : dateList) {
                Object filterValue = map.get("_id");
                map.put(dimensionality.get(0), filterValue);
                map.remove("_id");
            }
        } else {
            if (!CollectionUtils.isEmpty(leagueTableFilters)) {
                boolean isBreak = true;
                Set<String> stringSet = leagueTableFilters.keySet();
                for (Map map : dateList) {
                    for (String filterName : stringSet) {
                        Object filterValue = map.get(filterName);
                        if (!StringUtils.isEmpty(filterValue)) {
                            isBreak = false;

                            map.put(leagueTableFilters.get(filterName), filterValue);
                            map.remove(filterName);
                        }
                    }
                    if (isBreak) {
                        break;
                    }
                }
            }
        }
        return dateList;
    }

    /**
     * 替换下划线
     * @param s 字符串
     * @return 将下划线替换成点的字符串
     */
    private String replaceUnderLine(String s) {
        String underLine = "_";
        if (s.contains(underLine)) {
            return s.replace(underLine, ".");
        }
        return s;
    }

    /**
     * 截取下划线的后半部分
     * @param s 字符串
     * @return 下划线后的部分
     */
    private String subUnderLine(String s) {
        String underLine = "_";
        if (s.contains(underLine)) {
            String[] strings = s.split(underLine);
            return strings[1];
        }
        return s;
    }

//    /**
//     * 设置参数的具体的值
//     */
//    public void setFilterValue(Integer siteId, RobotType robotType,List<FormFilterDTO> formFilterDTOS,List<OptionValueDTO> agvIdList){
//        String filterName;
//        List<String> keyStrings;
//        Map<String,String> nameValues;
//        for (FormFilterDTO formFilterDTO : formFilterDTOS) {
//            //判断是否需要查询agvId
//            if (ReportFormConstant.AGV_ID.equals(formFilterDTO.getFieldAlias())) {
////                List<OptionValueDTO> agvIdList = new ArrayList<>();
////                List<AGV> agvs = agvRepository.findAllAgvIdBysiteId(siteId);
////                String agvId;
////                for (AGV agv : agvs) {
////                    agvId = agv.getRobotId();
////                    agvIdList.add(new OptionValueDTO(agvId , agvId));
////                }
//                formFilterDTO.setOptions(agvIdList);
//            }else if (ReportFormConstant.ERROR_CODE.equals(formFilterDTO.getFieldAlias())) {
//                //判断是否需要查询错误码
//                List<OptionValueDTO> errorCodeList = new ArrayList<>();
//                List<ErrorDefinition> errorDefinitions = errorDefinitionRepository.getAllByRobotType(robotType);
//                String errCodeName;
//                String errCode;
//                String name;
//                keyStrings = errorDefinitions.stream().map(ErrorDefinition::getErrorName).collect(Collectors.toList());
//                nameValues = i18nService.batchGetValueFromI18N(keyStrings,null,robotType);
//                String value;
//                for (ErrorDefinition errorDefinition : errorDefinitions) {
//                    errCodeName=errorDefinition.getErrorName();
//                    value = nameValues.get(errCodeName);
//                    if (!StringUtils.isEmpty(value)){
//                        errCodeName = value;
//                    }
//                    errCode=errorDefinition.getErrorCode();
//                    name = errCodeName + "(" + errCode + ")";
//                    errorCodeList.add(new OptionValueDTO(name, errCode));
//                }
//                formFilterDTO.setOptions(errorCodeList);
//            }else if (ReportFormConstant.ERROR_LEVEL.equals(formFilterDTO.getFieldAlias())) {
//                //判断是否需要查询错误级别
//                List<OptionValueDTO> errorLevelList = new ArrayList<>();
//                AggregationOperation groupOperation = Aggregation.group("level").count().as("count");
//                Aggregation aggregation = Aggregation.newAggregation(groupOperation);
//                AggregationResults<Map> results = mongoTemplate.aggregate(aggregation, ErrorDefinition.class, Map.class);
//                List<Map> levelList = results.getMappedResults();
//                Integer level=0;
//                String levelString;
//                String name;
//                String errorLevelDescribe;
//                Object levelObject;
//                keyStrings = new ArrayList<>(ReportFormConstant.ERROR_LEVEL_DESCRIBE.values());
//                nameValues = i18nService.batchGetValueFromI18N(keyStrings,null,robotType);
//                for (Map levelMap : levelList) {
//                    levelObject = levelMap.get("_id");
//                    if (levelObject!=null){
//                        level = (Integer) levelObject;
//                    }
//                    levelString = level.toString();
//                    errorLevelDescribe = ReportFormConstant.ERROR_LEVEL_DESCRIBE.get(level);
//                    errorLevelDescribe = nameValues.get(errorLevelDescribe);
//                    name = levelString + ":(" +errorLevelDescribe+")";
//                    errorLevelList.add(new OptionValueDTO(name, levelString));
//                }
//                formFilterDTO.setOptions(errorLevelList);
//            }else {
//                List<OptionValueDTO> options = formFilterDTO.getOptions();
//                if (!CollectionUtils.isEmpty(options)){
//                    keyStrings=options.stream().map(OptionValueDTO::getName).collect(Collectors.toList());
//                    nameValues = i18nService.batchGetValueFromI18N(keyStrings,null,robotType);
//                    String optionName;
//                    for (OptionValueDTO option : options) {
//                        optionName = nameValues.get(option.getName());
//                        option.setName(optionName);
//                    }
//                }
//            }
//
//            //从I18N查询对应的翻译值进行替换
//            filterName = i18nService.getValueFromI18n(formFilterDTO.getName());
//            formFilterDTO.setName(filterName);
//
//        }
//    }
//
//
//    /**
//     * 通过I18N进行翻译
//     * @param optionValueDTOS
//     * @return
//     */
//    public List<OptionValueDTO> processOptionValueByI18N(List<OptionValueDTO> optionValueDTOS,RobotType robotType){
//        if (CollectionUtils.isEmpty(optionValueDTOS)){
//            return new ArrayList<>();
//        }
//        List<String> stringList = optionValueDTOS.stream().map(OptionValueDTO::getName).collect(Collectors.toList());
//        Map<String, String> valueMaps = i18nService.batchGetValueFromI18N(stringList,null,robotType);
//        String value;
//        for (OptionValueDTO optionValueDTO : optionValueDTOS) {
//            value = valueMaps.get(optionValueDTO.getName());
//            if (!StringUtils.isEmpty(value)){
//                optionValueDTO.setName(value);
//            }
//        }
//        return optionValueDTOS;
//    }

//    /**
//     * 获取数据维度字典
//     * @return
//     */
//    public Map<String, List<OptionValueDTO>> getDimensionDictionary(){
//        Map<String, List<OptionValueDTO>> dimensionDictionary = ReportFormConstant.DIMENSION_DICTIONARY;
//        String sourceDescString = Util.GSON.toJson(dimensionDictionary);
//        Map<String, List<OptionValueDTO>> newDimensionDictionary = Util.GSON.fromJson(sourceDescString, new TypeToken<Map<String, List<OptionValueDTO>>>() {
//        }.getType());
//        Set<String> keySet = newDimensionDictionary.keySet();
//        List<OptionValueDTO> optionValueDTOList;
//        for (String key : keySet) {
//            optionValueDTOList = newDimensionDictionary.get(key);
//            this.processOptionValueByI18N(optionValueDTOList);
//        }
//        return newDimensionDictionary;
//    }
}
