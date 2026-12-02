package com.dao.certificate.entity;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Document(collection = "DaoApplyCertificateURL")
public class ApplyCertificateURL {
    @Id
    private String applyUrl;
}
