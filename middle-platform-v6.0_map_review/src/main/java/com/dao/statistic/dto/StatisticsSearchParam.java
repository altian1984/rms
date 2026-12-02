package com.dao.statistic.dto;

import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import com.dao.translate.MessageConstant;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * @author：wangrifeng
 * @date: 2020/8/25
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsSearchParam {

    private Integer siteId;

    private String customTaskCode;

    private String taskType;

    private List<String> vehicleCodes;

    private String vehicleModel;

    private String codeType;

    private List<String> targetLocationIds;

    private List<String> stationCodes;
    /**
     * 车组code
     */
    //private List<String> groupCodes;
//    //过去 时间区间
//    private Integer cycle;
//
//    private Integer unit;

    //private AGVSearchType agvSearchType;

    private List<Object> agvSearchTypeValue;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    private boolean needStatistic = false;

    public Query buildQuery() throws RMSException {
        Query query = new Query();
        Criteria c1 = new Criteria();
        if (siteId == null) {
            throw new RMSException(ResultCode.FAILED.getCode(), MessageConstant.PLATFORM_WCSEXCEPTION_SITEIDISEMPTY);
        } else {
            c1.and("siteId").is(siteId);
        }
        c1.and("startTime").gte(startTime).lte(endTime);

        if(!CollectionUtils.isEmpty(targetLocationIds)){
            c1.and("targetLocationIds").in(targetLocationIds);
        }
        query.addCriteria(c1);
        return query;
    }
}
