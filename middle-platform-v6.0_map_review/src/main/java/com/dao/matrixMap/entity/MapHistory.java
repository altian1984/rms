package com.dao.matrixMap.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * @author：wangrifeng
 * @date: 2020/6/16
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "mapHistoryBackUpIndexs", def = "{siteId : 1, editedDate : 1 }")
        })
@Document(collection = "DaoMatrixMapHistory")
public class MapHistory implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private Integer siteId;

    private String historyVersion;

    private String mapId;

    private String eVer;

    private String mVer;

    private String matrixMapZip;

    @Transient
    private MatrixMap matrixMap;

    /**
     * 修改用户名
     */
    private String editor =  UserThreadLocalManager.getUserName();

    /**
     * 修改时间
     */
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime editedDate = LocalDateTime.now();

}
