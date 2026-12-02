package com.dao.certificate.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document("DaoVerificationCodeHistory")
public class VerificationCodeHistory {
    @Id
    private String id;

    /**
     * 证书id
     */
    private String licenseId;

    /**
     * 启动码
     */
    private Integer startUpCode;

    /**
     * 状态
     */
    private Boolean status = false;
}
