package com.dao.onlineupgrade.entity;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoOnlineUpgradeOperateRecord")
public class OnlineUpgradeOperateRecord {
    private String userId;
    private String userName;
    private OnlineUpgradeOperateType type;
    private List<String> fileNames;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime = LocalDateTime.now();
}
