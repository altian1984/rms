package com.dao.common.error;

import com.dao.memory.GlobalMemory;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.entity.error.ErrorDefinition;
import com.dao.entity.error.ErrorLevel;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import com.dao.util.JsonUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.PathResource;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-06-18 11:35
 */
@Slf4j
@Service
public class ErrorDefinitionService {

    @Autowired
    private ErrorDefinitionRepository errorDefinitionRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private I18nService i18nService;

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }


    /**
     * 添加vehicle故障定义
     *
     * @param errorDefinition
     */
    public void saveErrorDefinition(ErrorDefinition errorDefinition) {
        if (StringUtils.isEmpty(errorDefinition.getErrorCode())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.errorCodeIsEmpty");
        }
        if(errorDefinition.getId() == null){
            ErrorDefinition one = errorDefinitionRepository.getByErrorCodeAndAdapterType(errorDefinition.getErrorCode(), errorDefinition.getAdapterType());
            if(null != one){
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.errorCodeIsExist", errorDefinition.getErrorCode());
            }
        }else{
            errorDefinition.setUpdatedByUser(UserThreadLocalManager.getUserName());
            errorDefinition.setUpdateTime(LocalDateTime.now());
        }
        errorDefinitionRepository.save(errorDefinition);
    }

    /**
     * 添加vehicle故障定义
     *
     * @param errorDefinition
     */
    public void addErrorDefinition(ErrorDefinition errorDefinition) {
        if (StringUtils.isEmpty(errorDefinition.getErrorCode())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.errorCodeIsEmpty");
        }
        ErrorDefinition one = errorDefinitionRepository.getByErrorCodeAndAdapterType(errorDefinition.getErrorCode(), errorDefinition.getAdapterType());
        if (one != null) {
            errorDefinition.setId(one.getId());
        }
        errorDefinition.setUpdatedByUser(UserThreadLocalManager.getUserName());
        errorDefinition.setUpdateTime(LocalDateTime.now());
        errorDefinitionRepository.save(errorDefinition);
    }

    /**
     * 修改vehicle故障定义
     *
     * @param errorDefinition
     */
    public void updateErrorDefinition(ErrorDefinition errorDefinition) {
        if (StringUtils.isEmpty(errorDefinition.getId())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.idIsEmpty");
        }

        ErrorDefinition one = errorDefinitionRepository.getById(errorDefinition.getId());
        if (one == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.idIsEmpty", errorDefinition.getId());
        }
        ErrorDefinition two = errorDefinitionRepository.getByErrorCodeAndAdapterType(errorDefinition.getErrorCode(), errorDefinition.getAdapterType());
        if (two != null && !two.getId().equals(errorDefinition.getId())) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.errorCodeIsExist", errorDefinition.getErrorCode());
        }

        errorDefinition.setUpdatedByUser(UserThreadLocalManager.getUserName());
        errorDefinition.setUpdateTime(LocalDateTime.now());
        errorDefinitionRepository.save(errorDefinition);
    }

    /**
     * 删除故障定义
     *
     * @param id
     */
    public void deleteErrorDefinition(String id) {
        ErrorDefinition one = errorDefinitionRepository.getById(id);
        if (one == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.errorDefinitionNotExist", id);
        }
        errorDefinitionRepository.delete(one);
    }

    /**
     * 批量删除故障定义
     *
     * @param ids
     */
    public void batchDeleteErrorDefinition(List<String> ids) {
        if (!CollectionUtils.isEmpty(ids)) {
            for (String id : ids) {
                deleteErrorDefinition(id);
            }
        }
    }

    /**
     * 根据id查询故障定义
     *
     * @param id
     * @return
     */
    public ErrorDefinition selectErrorDefinitionById(String id) {
        return errorDefinitionRepository.getById(id);
    }


    /**
     * 分页查询故障定义
     *
     * @param errorDefinitionSearchParam
     * @return
     * @throws Exception
     */
    public PageResponseData<ErrorDefinition> selectErrorDefinitionByPage(ErrorDefinitionSearchParam errorDefinitionSearchParam) {
        Query query = errorDefinitionSearchParam.buildQueryByPage();

        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(errorDefinitionSearchParam.getCurrent());
        if (!errorDefinitionSearchParam.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_PAGE_PAGESIZEPARAMERROR);
        }
        //每页条数
        pageable.setPageSize(errorDefinitionSearchParam.getSize());

        //查询出一共的条数
        Long count = mongoTemplate.count(query, ErrorDefinition.class);
        Integer totalPage = count.intValue() / errorDefinitionSearchParam.getSize() + 1;

        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.ASC, "errorCode"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);

        //查询
        List<ErrorDefinition> list = mongoTemplate.find(query.with(pageable), ErrorDefinition.class);

        //转换
        list = this.processErrorDefinitionByI18N(list);
        PageResponseData<ErrorDefinition> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, errorDefinitionSearchParam.getCurrent(), errorDefinitionSearchParam.getSize(), count.intValue(), totalPage);
        return pageResponseData;
    }


    /**
     * 查询故障定义集合
     *
     * @return
     * @throws Exception
     */
    public List<ErrorDefinition> selectErrorDefinitionList(ErrorDefinitionSearchParam searchParam) throws Exception {
        if (searchParam != null) {
            if (!StringUtils.isEmpty(searchParam.getErrorName())) {
                String                errorName = searchParam.getErrorName();
                List<ErrorDefinition> errorList = errorDefinitionRepository.findAll();
                if (!CollectionUtils.isEmpty(errorList)) {
                    List<String> keyList = new ArrayList<>();
                    errorList.forEach(errorDefinition -> {
                        keyList.add(errorDefinition.getErrorName());
                    });
                    Map<String, String> values = i18nService.batchGetValueFromI18N(keyList, null);
                    if (!CollectionUtils.isEmpty(values)) {
                        for (String s : values.keySet()) {
                            if (values.get(s).equals(errorName)) {
                                searchParam.setErrorName(s);
                                break;
                            }
                        }
                    }
                }
            }
        }
        Query query = searchParam.buildQueryByList();
        List<ErrorDefinition> errorDefinitionList = mongoTemplate.find(query, ErrorDefinition.class);
        if(!CollectionUtils.isEmpty(errorDefinitionList)){
            for (ErrorDefinition errorDefinition : errorDefinitionList){
                String adapterTypeName = i18nService.getValueFromI18n(GlobalMemory.adapterTypes.get(errorDefinition.getAdapterType()));
                errorDefinition.setAdapterTypeName(adapterTypeName);
                String errorNameTranslation = i18nService.getValueFromI18n(errorDefinition.getErrorName());
                errorDefinition.setErrorNameTranslation(errorNameTranslation);
            }
            return this.processErrorDefinitionByI18N(errorDefinitionList);
        }else{
            return new ArrayList<>();
        }
    }

    /**
     * 将key转换为I18N中的值
     *
     * @param errorDefinitionList
     * @return
     */
    private List<ErrorDefinition> processErrorDefinitionByI18N(List<ErrorDefinition> errorDefinitionList) {
        if (CollectionUtils.isEmpty(errorDefinitionList)) {
            return null;
        }
        List<String> keyList = new ArrayList<>();
        for (ErrorDefinition errorDefinition : errorDefinitionList) {
            keyList.add(errorDefinition.getErrorType());
            keyList.add(errorDefinition.getErrorName());
            keyList.add(errorDefinition.getErrDataDefinition());
            keyList.add(errorDefinition.getDescription());
            if(!CollectionUtils.isEmpty(errorDefinition.getAdditionalInfo())){
                errorDefinition.getAdditionalInfo().keySet().forEach(item->{
                    keyList.add(errorDefinition.getAdditionalInfo().get(item));
                });
            }
        }
        Map<String, String> values = i18nService.batchGetValueFromI18N(keyList, null);
        if (!CollectionUtils.isEmpty(values)) {
            for (ErrorDefinition errorDefinition : errorDefinitionList) {
                if (values.get(errorDefinition.getErrorType()) != null) {
                    errorDefinition.setErrorType(values.get(errorDefinition.getErrorType()));
                }

                if (values.get(errorDefinition.getErrorName()) != null) {
//                    errorDefinition.setErrorName(values.get(errorDefinition.getErrorName()));
                    errorDefinition.setErrorNameTranslation(values.get(errorDefinition.getErrorName()));
                }

                if (values.get(errorDefinition.getErrDataDefinition()) != null) {
                    errorDefinition.setErrDataDefinition(values.get(errorDefinition.getErrDataDefinition()));
                }

                if (values.get(errorDefinition.getDescription()) != null) {
                    errorDefinition.setDescription(values.get(errorDefinition.getDescription()));
                }
                if (!CollectionUtils.isEmpty(errorDefinition.getAdditionalInfo())) {
                    Map<String,String> additionalInfoTranslation = new HashMap<>();
                    errorDefinition.getAdditionalInfo().keySet().forEach(item->{
                        if (values.get(errorDefinition.getAdditionalInfo().get(item)) != null) {
                            additionalInfoTranslation.put(item,values.get(errorDefinition.getAdditionalInfo().get(item)));
//                            errorDefinition.getAdditionalInfo().put(item,values.get(errorDefinition.getAdditionalInfo().get(item)));
                        }
                    });
                    errorDefinition.setAdditionalInfoTranslation(additionalInfoTranslation);

                }

//                if (values.get(errorDefinition.getAdditionalContent()) != null) {
//                    errorDefinition.setAdditionalContent(values.get(errorDefinition.getAdditionalContent()));
//                }
            }
        }

        return errorDefinitionList;
    }


    /**
     * 从json文件将故障定义存到mongodb
     *
     * @param vehicleModel
     * @param adapterType
     * @param filePath
     */
    public void addErrorDefinitionFormJsonFile(String vehicleModel,String adapterType, String filePath) {
        List<ErrorDefinition> errorDefinitions = getErrorDefinitions(filePath);
        if (!CollectionUtils.isEmpty(errorDefinitions)) {
            for (ErrorDefinition errorDefinition : errorDefinitions) {
                if (null == errorDefinition || null == errorDefinition.getErrorCode() || errorDefinition.getErrorCode().isEmpty()) {
                    continue;
                }
                errorDefinition.setAdapterType(adapterType);
                errorDefinition.setVehicleModel(vehicleModel);
                addErrorDefinition(errorDefinition);
            }
        }
    }

    /**
     * 错误定义初始化
     */
    public void errorDefinitionInit(String vehicleModel,String adapterType, String filePath) {
        long number = errorDefinitionRepository.countByAdapterType(adapterType);
        if (number == 0) {
            List<ErrorDefinition> errorDefinitions = getErrorDefinitions(filePath);
            if (!CollectionUtils.isEmpty(errorDefinitions)) {
                for (ErrorDefinition errorDefinition : errorDefinitions) {
                    errorDefinition.setAdapterType(adapterType);
                    errorDefinition.setVehicleModel(vehicleModel);
                    addErrorDefinition(errorDefinition);
                }
            }
        } else {
            rmsLogService.info(null,"errorDefinition 已存在[{}]条,无需初始化", number);
        }
    }

    /**
     * 读取错误定义的问题位置
     *
     * @return
     */
    public List<ErrorDefinition> getErrorDefinitions(String filePath) {
        String            path;
        InputStream           inputStream = null;
        InputStreamReader     reader      = null;
        List<ErrorDefinition> dtos;

        try {
            path = System.getProperty("user.dir");
            path = path + filePath;
//            log.info("错误定义文件路径:"+path);
            File file = new File(path);
            if (file.exists()) {
                inputStream = new PathResource(path).getInputStream();
            } else {
                inputStream = ErrorDefinition.class.getResourceAsStream(filePath);
//                log.info("errorDefinition不存在外部文件,使用内部文件");
            }
            reader = new InputStreamReader(inputStream);
            dtos = JsonUtils.getGson().fromJson(reader, new TypeToken<List<ErrorDefinition>>() {
            }.getType());
        } catch (IOException e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.getErrorDefinitionIoFail");
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.readDefaultErrorDefinitionFail");
        } finally {
            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"错误定义reader流关闭异常");
            }
            try {
                if (inputStream != null) {
                    inputStream.close();
                }
            } catch (IOException e) {
                rmsLogService.error(null,"错误定义io流关闭异常");
            }
        }
        return dtos;
    }

    /**
     * 将故障定义列表数据导出成json文件
     *
     * @param response
     * @param batchExportErrorDefinitionDTO
     */
    public void batchExportErrorDefinitionJsonFile(HttpServletResponse response, BatchExportErrorDefinitionDTO batchExportErrorDefinitionDTO) {
        List<ExportErrorDefinitionJsonDTO> jsonDTOList;

        //如果ids是空就查询所有数据，不为空根据id查询数据
        if (CollectionUtils.isEmpty(batchExportErrorDefinitionDTO.getIds())) {
            jsonDTOList = mongoTemplate.findAll(ExportErrorDefinitionJsonDTO.class, "errorDefinition");
        } else {
            Query query = new Query();
            query.addCriteria(Criteria.where("_id").in(batchExportErrorDefinitionDTO.getIds()));
            jsonDTOList = mongoTemplate.find(query, ExportErrorDefinitionJsonDTO.class, "errorDefinition");
        }

        //判断查询出来的数据是否为空，不为空json格式化并导出数据
        if (!CollectionUtils.isEmpty(jsonDTOList)) {
            OutputStream toClient = null;
            try {
                //设置响应格式
                response.setHeader("content-type", "application/octet-stream");
                response.setContentType("application/octet-stream");

                //下载文件能正常显示中文
                response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode("故障定义json数据.json", "UTF-8"));
                response.addHeader("fileName", URLEncoder.encode("故障定义json数据.json", "UTF-8"));

                Gson gson = new GsonBuilder().setPrettyPrinting().create();
                toClient = new BufferedOutputStream(response.getOutputStream());
                toClient.write(gson.toJson(jsonDTOList).getBytes());
                toClient.flush();
            } catch (IOException e) {
                e.printStackTrace();
                throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.errorDefinition.exportErrorDefinitionFail", e.getMessage());
            } finally {
                if (null != toClient) {
                    try {
                        toClient.close();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                }
            }
        }
    }

    /**
     * 判断errorCode是否是等级4或者5
     *
     * @param errorCode
     * @param adapterType
     * @return
     */
    public boolean isErrorLevel4Or5(String errorCode, String adapterType) {
        ErrorDefinition one = errorDefinitionRepository.getByErrorCodeAndAdapterType(errorCode, adapterType);
        if (one != null && one.getLevel()!=null && one.getLevel().equals(ErrorLevel.ERROR)) {
            return true;
        }
        return false;
    }

    /**
     * 获取ErrorDefinition
     *
     * @param errorCode
     * @param adapterType
     * @return
     */
    public ErrorDefinition getErrorDefinition(String errorCode, String adapterType) {
        return errorDefinitionRepository.getByErrorCodeAndAdapterType(errorCode, adapterType);
    }

    /**
     * 查询错误定义忽略大小写
     *
     * @param errorCode
     * @return
     */
    public ErrorDefinition getErrorDefinitionIgnoreCase(String errorCode, String adapterType) {
        if (errorCode == null || adapterType == null) {
            return null;
        }
        Query query = new Query();
        Criteria criteria = Criteria.where("errorCode").regex(errorCode, "i");
        criteria.and("adapterType").is(adapterType);
        query.addCriteria(criteria);
        return mongoTemplate.findOne(query, ErrorDefinition.class);
    }
}
