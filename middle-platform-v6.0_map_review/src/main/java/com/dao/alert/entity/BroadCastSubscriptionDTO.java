package com.dao.alert.entity;

import lombok.Data;

import java.util.List;

@Data
public class BroadCastSubscriptionDTO {

    // 广播频道ID
    private List<String> channelIds;
    //订阅用户Id
    private String userId;
    //订阅用户
    private String userName;
    //订阅用户 邮箱
    private String userMail;
}
