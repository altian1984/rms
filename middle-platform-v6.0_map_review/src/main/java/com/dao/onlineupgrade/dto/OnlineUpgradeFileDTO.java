package com.dao.onlineupgrade.dto;

import lombok.Data;

@Data
public class OnlineUpgradeFileDTO {
    private String fileName;
    private String latestModifyTime;
    private String size;
    private String path;
    private boolean main;
    private int seq;
    private String uploadUser;
}
