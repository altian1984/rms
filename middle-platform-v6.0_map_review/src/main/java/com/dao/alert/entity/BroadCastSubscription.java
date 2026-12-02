package com.dao.alert.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "DaoBroadCastSubscription")
@CompoundIndexes(
        {
                @CompoundIndex(name = "broadCastSubscriptionIndexs", def = "{siteId : 1}")
        })
public class BroadCastSubscription {
    @Id
    private String id;
    // 广播频道ID
    private String broadCastId;
    //订阅用户Id
    private String userId;
    //订阅用户
    private String userName;
    //订阅用户 邮箱
    private String userMail;
}
