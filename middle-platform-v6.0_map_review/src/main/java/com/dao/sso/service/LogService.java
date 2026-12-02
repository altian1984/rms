package com.dao.sso.service;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.sso.dto.LogSearchParam;
import com.dao.sso.entity.Log;
import com.dao.sso.entity.LogModuleEnum;
import com.dao.sso.repository.LogRepository;
import com.dao.translate.MessageConstant;
import com.dao.util.CompressionUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author：wangrifeng
 * @date: 2020/8/4
 */
@Slf4j
@Service
public class LogService {

    @Autowired
    private LogRepository logRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    private static List<String> modules = new ArrayList<>();

    static {
        modules.add(LogModuleEnum.COORDINATOR.getCode());
        modules.add(LogModuleEnum.LATENTLIFTWCS.getCode());
        modules.add(LogModuleEnum.TOTEWCS.getCode());
        modules.add(LogModuleEnum.FORKLIFTWCS.getCode());
        modules.add(LogModuleEnum.RCS.getCode());
        modules.add(LogModuleEnum.I18N.getCode());
    }

    public void saveOrUpdateLog(Log log){
        try {
            if((log.getZipRequest() != null && log.getZipRequest().length() > 10000000) || (log.getZipResponse() != null && log.getZipResponse().length() > 10000000)){
                return;
            }
            if(log.getType().equals("GET")){
                return;
            }
            if(log.getZipRequest() != null){
                try {
                    log.setZipRequest(CompressionUtil.compress(log.getZipRequest()));
                }catch (Exception e){
                    log.setRequestTx(log.getZipRequest());
                    log.setZipRequest(null);
                }
            }
            if(log.getZipResponse() != null){
                try {
                    log.setZipResponse(CompressionUtil.compress(log.getZipResponse()));
                }catch (Exception e){
                    log.setResponseTx(log.getZipResponse());
                    log.setZipResponse(null);
                }
            }
            logRepository.save(log);
        }catch (Exception e){
            e.printStackTrace();
        }
    }

    public List<String> getModules(){
        return modules;
    }

    public PageResponseData<Log> getLogs(LogSearchParam param){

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
        Long total = mongoTemplate.count(query, Log.class);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        List<Sort.Order> orders = new ArrayList<>();
        if(StringUtils.isEmpty(param.getOrder()) || param.getOrder().equals("DESC")){
            orders.add(new Sort.Order(Sort.Direction.DESC, "createtime"));
        }else{
            orders.add(new Sort.Order(Sort.Direction.ASC, "createtime"));
        }
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);
        //查询
        List<Log> list = mongoTemplate.find(query.with(pageable), Log.class);
        list = list.stream().filter(apiLog->{
            //if(apiLog.getStatus().equals("success"))
                //apiLog.setResponseTx("");
//            if(apiLog.getRequestTx().length() >= 300){
//                String requestTx = apiLog.getRequestTx();
//                apiLog.setRequestTx(requestTx.substring(0,300)+"...");
//            }
            if(apiLog.getZipResponse() != null){
                try {
                    apiLog.setResponseTx(CompressionUtil.decompress(apiLog.getZipResponse()));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
            //接口单独给
//            if(apiLog.getZipRequest() != null){
//                try {
//                    apiLog.setRequestTx(CompressionUtil.decompress(apiLog.getZipRequest()));
//                } catch (IOException e) {
//                    e.printStackTrace();
//                }
//            }
            return true;
        }).collect(Collectors.toList());

        PageResponseData<Log> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    public String getResponseText(String id) {
        Log log = logRepository.findById(id).orElse(null);
        if (log != null){
            try {
                return CompressionUtil.decompress(log.getZipRequest());
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        return null;
    }
}
