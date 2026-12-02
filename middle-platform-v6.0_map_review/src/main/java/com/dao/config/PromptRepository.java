package com.dao.config;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

@Component
public interface PromptRepository extends MongoRepository<Prompt, String> {

}
