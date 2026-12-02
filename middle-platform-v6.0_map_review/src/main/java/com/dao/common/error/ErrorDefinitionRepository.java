package com.dao.common.error;

import com.dao.entity.error.ErrorDefinition;
import org.springframework.data.mongodb.repository.MongoRepository;

/**
 * @author wangrifeng
 * @description:
 * @date 2019-06-18 11:32
 */
public interface ErrorDefinitionRepository extends MongoRepository<ErrorDefinition, String> {

//    @Query(value = "{'errorCode':?0}")
//    ErrorDefinition getErrorDefinitionByErrorCode(String errorCode);

    /**
     * 根据错误码和adapter类型查询
     *
     * @param errorCode
     * @param adapterType
     * @return
     */
    ErrorDefinition getByErrorCodeAndAdapterType(String errorCode, String adapterType);

    /**
     * 根据id查询
     *
     * @param id
     * @return
     */
    ErrorDefinition getById(String id);

    /**
     * 根据vehicle类型统计数量
     *
     * @param adapterType
     * @return
     */
    Integer countByAdapterType(String adapterType);
}
