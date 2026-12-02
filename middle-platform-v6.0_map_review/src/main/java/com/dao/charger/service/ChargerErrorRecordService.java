package com.dao.charger.service;

import com.dao.charger.entity.ChargeErrorCode;
import com.dao.charger.entity.ChargeErrorRecordSearchParam;
import com.dao.charger.repository.ChargerErrorRecordRepository;
import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.adapter.charger.ChargerStatusDTO;
import com.dao.entity.charger.ChargerErrorRecord;
import com.dao.entity.error.ErrorLevel;
import com.dao.translate.I18nService;
import com.dao.translate.MessageConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 充电桩错误信息
 *
 * @author wallen
 * @date 2022/8/31 17:00
 */
@Slf4j
@Service
public class ChargerErrorRecordService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ChargerErrorRecordRepository chargerErrorRecordRepository;
    @Autowired
    private MongoTemplate mongoTemplate;

    @Autowired
    private I18nService i18nService;

    /**
     * 保存充电桩错误记录
     *
     * @param siteId
     * @param chargerStatusDTO
     */
    public void saveChargerErrorRecord(Integer siteId, ChargerStatusDTO chargerStatusDTO) {
        if (null == chargerStatusDTO || chargerStatusDTO.getOthers().isEmpty()
                || !chargerStatusDTO.getOthers().containsKey("errorCode")) {
            return;
        }
        String errorCode = chargerStatusDTO.getOthers().get("errorCode").toString();
        String adapterType = chargerStatusDTO.getAdapterType();
        Query query = new Query();
        Criteria criteria = new Criteria();
        criteria.and("siteId").is(siteId)
                .and("errorCode").is(errorCode)
                .and("chargerId").is(chargerStatusDTO.getChargerId())
                .and("adapterType").is(adapterType);
        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        query.addCriteria(criteria).with(sort).limit(1);
        ChargerErrorRecord chargerErrorRecord = mongoTemplate.findOne(query, ChargerErrorRecord.class);
        if (chargerErrorRecord != null && Duration.between(LocalDateTime.now(), chargerErrorRecord.getUpdateTime()).getSeconds() <= 30L) {
            //如果30s内再次上报，认为重复，增加次数计数
            chargerErrorRecord.setCount(chargerErrorRecord.getCount() + 1);
        } else {
            chargerErrorRecord = new ChargerErrorRecord();
            chargerErrorRecord.setSiteId(siteId);
            chargerErrorRecord.setErrorCode(errorCode);
            chargerErrorRecord.setErrorName("adapter.chargerErrorDefinition.mushiny." + errorCode + ".errorName");
            chargerErrorRecord.setErrorName("adapter.chargerErrorDefinition.mushiny." + errorCode + ".description");
            chargerErrorRecord.setChargerId(chargerStatusDTO.getChargerId());
            chargerErrorRecord.setAdapterType(adapterType);
            chargerErrorRecord.setLevel(ErrorLevel.ERROR);
            chargerErrorRecord.setCreateTime(LocalDateTime.now());
        }
        chargerErrorRecord.setUpdateTime(LocalDateTime.now());
        chargerErrorRecordRepository.save(chargerErrorRecord);
    }

    /**
     * 获取充电桩错误记录
     * @param param
     */
    public PageResponseData<ChargerErrorRecord> getChargerErrorRecord(ChargeErrorRecordSearchParam param) {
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
        Long total = mongoTemplate.count(query, ChargerErrorRecord.class);

        List<Sort.Order> orders = new ArrayList<>();
        orders.add(new Sort.Order(Sort.Direction.DESC, "updateTime"));
        Sort sort = Sort.by(orders);
        pageable.setSort(sort);

        //查询
        List<ChargerErrorRecord> list = mongoTemplate.find(query.with(pageable), ChargerErrorRecord.class);
        list = this.processChargeErrorRecordByI18N(list);
        Integer totalPage;
        if (total % param.getSize() == 0) {
            totalPage = total.intValue() / param.getSize();
        } else {
            totalPage = total.intValue() / param.getSize() + 1;
        }
        PageResponseData<ChargerErrorRecord> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, param.getCurrent(), param.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }

    /**
     * name和description翻译
     * @param chargeErrorRecordDTOList
     * @return
     */
    public List<ChargerErrorRecord> processChargeErrorRecordByI18N(List<ChargerErrorRecord> chargeErrorRecordDTOList) {
        if (CollectionUtils.isEmpty(chargeErrorRecordDTOList)) {
            return new ArrayList<>(1);
        }
        List<String> keyStrings = new ArrayList<>();
        for (ChargerErrorRecord chargerErrorRecord : chargeErrorRecordDTOList) {
            keyStrings.add(chargerErrorRecord.getErrorName());
            keyStrings.add(chargerErrorRecord.getDescription());
        }
        Map<String, String> values = i18nService.batchGetValueFromI18N(keyStrings, null);
        String descriptionValue;
        String titleValue;
        for (ChargerErrorRecord chargerErrorRecord : chargeErrorRecordDTOList) {
            titleValue = values.get(chargerErrorRecord.getErrorName());
            if (StringUtils.isNotEmpty(titleValue)) {
                chargerErrorRecord.setErrorName(titleValue);
            }
            descriptionValue = values.get(chargerErrorRecord.getDescription());
            if (StringUtils.isNotEmpty(descriptionValue)) {
                chargerErrorRecord.setDescription(descriptionValue);
            }
        }
        return chargeErrorRecordDTOList;
    }

    /**
     * 获取充电桩故障编码国际化
     * @return
     */
    public Map<String, String> getChargeErrorCode() {
        ChargeErrorCode[] values = ChargeErrorCode.values();
        Map<String, String> errorCodeTranslate = new HashMap<>();
        String translateKey = "adapter.chargerErrorDefinition.mushiny.";
        for (ChargeErrorCode chargeErrorCode : values){
            String translate = i18nService.getValueFromI18n(translateKey + chargeErrorCode.getCode() + ".errorName");
            errorCodeTranslate.put(chargeErrorCode.getCode(), translate);
        }
        return errorCodeTranslate;
    }
}
