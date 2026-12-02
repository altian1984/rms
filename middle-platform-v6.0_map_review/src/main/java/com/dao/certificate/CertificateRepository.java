package com.dao.certificate;

import com.dao.certificate.entity.Certificate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

/**
 * @author altian
 * @date 2021/08/11
 */
@Repository
public interface CertificateRepository extends MongoRepository<Certificate, String> {


}
