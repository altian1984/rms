package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoTimeZone")
@CompoundIndexes({
        @CompoundIndex(name = "platFormTimeZoneIndex", def = "{systemName : 1}")
})
public class TimeZone {

    /**
     * 本地
     */
    @Id
    private String systemName;
    /**
     * 系统时区
     */
    private String systemTimeZone;
    /**
     * 系统时间
     */
    private LocalDateTime systemTime;

    /**
     * 本地
     */
    @Transient
    private String localName;
    /**
     * 本地时区
     */
    @Transient
    private String localTimeZone;
    /**
     * 本地时间
     */
    @Transient
    private LocalDateTime localTime;

    /**
     * 用户
     */
    @Transient
    private String userName;
    /**
     * 用户时区
     */
    @Transient
    private String userTimeZone;
    /**
     * 用户时间
     */
    @Transient
    private LocalDateTime userTime;
}
