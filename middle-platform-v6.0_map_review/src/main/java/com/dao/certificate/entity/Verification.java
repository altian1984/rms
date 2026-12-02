package com.dao.certificate.entity;

import com.dao.certificate.CertificateInfo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.dao.certificate.dto.SystemHardwareDTO;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "DaoVerification")
public class Verification {
    /**
     * 授权的信息
     */
    @Id
    @JsonIgnore
    private String licenseId;

    /**
     * 硬件信息
     */
    @JsonIgnore
    private SystemHardwareDTO systemHardwareDTO;

    /**
     * 授权信息
     */
    @JsonIgnore
    private CertificateInfo systemInfoDTO;

    /**
     * 随机UUID
     */
    //private String uuId;
    /**
     * 系统启动次数
     */
    @JsonIgnore
    private Integer startUpTimes = 1;

    /**
     * 启动码
     */
    @Transient
    @JsonIgnore
    private Integer startUpCode;

    /**
     * 启动状态
     */
    private Boolean status = false;

    /**
     * 授权信息以及启动信息加密后的token
     */
    private String token;

    /**
     * 验证次数
     */
    private Integer checkTimes = 0;

    private Boolean readUsbDevice;

    /**
     * 验收时间
     */
    private String acceptanceDay = null;
}
