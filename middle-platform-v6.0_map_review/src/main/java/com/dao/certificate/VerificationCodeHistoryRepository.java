package com.dao.certificate;

import com.dao.certificate.entity.VerificationCodeHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface VerificationCodeHistoryRepository extends MongoRepository<VerificationCodeHistory, String> {
    Integer countByLicenseIdAndStartUpCode(String licenseId, Integer startUpCode);

    Integer countByLicenseId(String licenseId);
}
