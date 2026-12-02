package com.dao.certificate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "DaoSystemHardwareInfoDTO")
public class SystemHardwareDTO {
    //mac地址
    private String macAddress;

    //电脑序列号
    @Transient
    @Id
    private String serialnumber;

    //申请码
    //private String applyToken;

    //电脑制造商
//    @Transient
//    private String manufacturer;

    //电脑的型号
//    @Transient
//    private String model;

    //cpu标识符
    @Transient
    private String identifier;

    //cpu处理器ID
    @Transient
    private String processorId;

    //硬盘型号列表
    //@Transient
    //private List<String> diskModels;

}
