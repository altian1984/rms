package com.dao.action;

import com.dao.entity.action.ActionTemplate;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;


@Component
public interface ActionTemplateRepository extends MongoRepository<ActionTemplate, String> {

}
