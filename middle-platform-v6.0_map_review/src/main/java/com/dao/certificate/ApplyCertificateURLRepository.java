package com.dao.certificate;

import com.dao.certificate.entity.ApplyCertificateURL;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface ApplyCertificateURLRepository extends MongoRepository<ApplyCertificateURL, String> {
}
