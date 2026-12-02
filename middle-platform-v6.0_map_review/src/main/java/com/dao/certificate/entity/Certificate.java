package com.dao.certificate.entity;

import com.dao.entity.common.BaseEntity;
import lombok.Data;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@Document(collection = "Certificate")
public class Certificate extends BaseEntity {
    private List<String> certificate;

}
