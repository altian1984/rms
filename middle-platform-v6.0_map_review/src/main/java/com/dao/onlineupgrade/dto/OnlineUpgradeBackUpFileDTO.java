package com.dao.onlineupgrade.dto;

import lombok.Data;

import java.util.List;

@Data
public class OnlineUpgradeBackUpFileDTO {
    private String fileName;
    private String latestModifyTime;
    private String path;
    private List<OnlineUpgradeBackUpDTO> children;
    private boolean isDirectory = true;
    private String type;// be或者fe 判断前后端
}
