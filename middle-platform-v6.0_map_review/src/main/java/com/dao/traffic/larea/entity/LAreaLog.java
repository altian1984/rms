package com.dao.traffic.larea.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.traffic.estop.entity.LogType;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.index.IndexDirection;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 急停配置信息
 */
@Document(collection = "DaoLAreaLog")
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "operatorIndexs", def = "{siteId : 1, operator : 1 }"),
                @CompoundIndex(name = "codeIndexs", def = "{siteId : 1, code : 1 }")
        })
public class LAreaLog implements Serializable {

    /**
     * 唯一编码
     */
    @Id
    private String id;

    /**
     * 操作类型
     */
    private LogType logType;

    /**
     * 操作时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    @Indexed(name = "logTime", direction = IndexDirection.DESCENDING)
    private LocalDateTime logTime = LocalDateTime.now();

    /**
     * 操作人
     */
    private String operator = UserThreadLocalManager.getUserName();

    /**
     * 区域ID
     */
    private Integer siteId;

    /**
     * 逻辑区ID
     */
    private String areaCode;

    /**
     * 急停编码
     */
    private String code;

    /**
     * 急停组
     */
    private String group;

    /**
     * 地图ID
     */
    private String mapId;

}
