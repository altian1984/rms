package com.dao.onlineupgrade.dto;

import lombok.Data;

import java.util.List;

@Data
public class OnlineUpgradeBackUpDTO {
    private String fileName;
    private String latestModifyTime;
    private String size;
    private String path;
    private List<OnlineUpgradeFileDTO> children;
    private boolean isDirectory;
    private String type;// be或者fe 判断前后端
    private String uploadUser;
}
