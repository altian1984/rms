package com.dao.sso.repository;

import com.dao.sso.entity.AppCode;
import com.dao.sso.entity.Role;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

/**
 * @author wangrifeng
 * @date 2019-01-20 20:41
 */
public interface RoleRepository extends MongoRepository<Role, String> {

    /**
     * 根据id获取角色
     *
     * @param id
     * @return
     */
    Role findRoleById(String id);

    /**
     * 根据id、code和appCode获取角色
     *
     * @param id
     * @param appCode
     * @return
     */
    Role findByIdAndAppCode(String id, AppCode appCode);

    /**
     * 根据appCode获取所有角色并按修改时间降序排序
     *
     * @param appCode
     * @return
     */
    List<Role> findAllByAppCodeOrderByUpdateTimeDesc(AppCode appCode);

    /**
     * 根据id集合获取所有角色
     *
     * @param id
     * @return
     */
    List<Role> findAllByIdIn(List<String> id);

    /**
     * 根据id获取时间戳
     *
     * @param id
     * @return
     */
    @Query(value = "{'_id':{$in:?0}}", fields = "{'id':1,'timestampCode':1}")
    List<Role> findTimestampCodeListByIdIn(List<String> id);

    /**
     * 根据id集合和appCode即code值获取特定角色
     * @param id
     * @param appCode
     * @return
     */
    List<Role> findAllByIdInAndAppCode(List<String> id, AppCode appCode);

    /**
     * 根据id集合和appCode获取特定角色
     * @param id
     * @param appCode
     * @param code
     * @return
     */
    //List<Role> findAllByIdInAndAppCodeAndCode(List<String> id, AppCode appCode, String code);
}
