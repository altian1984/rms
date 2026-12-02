package com.dao.sso.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "DaoServerInfo")
@Data
@AllArgsConstructor
@NoArgsConstructor
public class ServerInfo {

    @Id
    private String currentUrl;

    private String serverName;

    private boolean lockSuccess = false;

    private boolean highAvailable = true;

    protected Long lastLockTime = System.currentTimeMillis();

    @Transient
    private int heartbeatTimeout;
}
