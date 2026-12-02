package com.dao.sso.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.dao.util.DateUtil;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * <p>
 * 
 * </p>
 *
 * @author syf
 * @since 2019-08-01
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@CompoundIndexes(
        {
                @CompoundIndex(name = "logBackUpIndexs", def = "{siteId : 1, createtime : 1 }")
        })
@Document(collection = "DaoLog")
public class Log implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    private String brower;
    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime createtime = LocalDateTime.now();
    private String ip;
    private String url;
    private String type;
    private String module;
    private String operation;
    private String remarks;
    private String status;
    private Date updatetime;
    private String username;
    private Integer deleted;
    @JsonIgnore
    private String zipRequest;
    @JsonIgnore
    private String zipResponse;
    private String requestTx;
    private String responseTx;
    private long time;
    private String trackId;
    private Integer siteId;


    @Override
    public String toString() {
        return "Log{" +
        ", id=" + id +
        ", brower=" + brower +
        ", createtime=" + createtime +
        ", ip=" + ip +
//        ", module=" + module +
        ", operation=" + operation +
        ", remarks=" + remarks +
        ", status=" + status +
        ", updatetime=" + updatetime +
        ", username=" + username +
        ", deleted=" + deleted +
        ", requestTx=" + requestTx +
        ", responseTx=" + responseTx +
        "}";
    }
}
