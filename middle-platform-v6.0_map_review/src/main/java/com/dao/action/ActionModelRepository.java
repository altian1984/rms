package com.dao.action;

import com.dao.entity.action.ActionModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface ActionModelRepository extends MongoRepository<ActionModel, String> {

    List<ActionModel> findAllByIdIn(List<String> code);
}
