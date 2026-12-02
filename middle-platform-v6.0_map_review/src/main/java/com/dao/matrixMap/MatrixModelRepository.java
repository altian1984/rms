package com.dao.matrixMap;



import com.dao.matrixMap.entity.MatrixModel;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public interface MatrixModelRepository extends MongoRepository<MatrixModel, String> {
}
