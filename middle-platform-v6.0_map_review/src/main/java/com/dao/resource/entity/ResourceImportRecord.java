package com.dao.resource.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document("DaoResourceExportRecord")
public class ResourceImportRecord {
    private String id;

    private Integer siteId;

    /**
     * 导入的资源类型
     */
    private String resourceImportType;

    /**
     * 导入多少条
     */
    private Integer importCount;

    /**
     * 导入时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime importTime;

    /**
     * 导入人
     */
    private String importUser;
}
