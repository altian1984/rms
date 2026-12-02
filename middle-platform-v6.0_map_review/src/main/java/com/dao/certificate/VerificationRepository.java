package com.dao.certificate;

import com.dao.certificate.entity.Verification;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VerificationRepository extends MongoRepository<Verification,String> {
}
