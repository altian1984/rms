package com.dao.sso.repository;

import com.dao.sso.entity.WarehouseRole;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author zhuyc
 * @description: 仓库操作repository
 * @date 2019-09-29 15:00
 */
public interface WarehouseRoleRepository extends MongoRepository<WarehouseRole, String> {

    /**
     * 根据用户id获取相关联的仓库角色
     *
     * @param userId
     * @return
     */
    List<WarehouseRole> findAllByUserId(String userId);

    /**
     * 根据用户id和仓库编码获取仓库角色
     *
     * @param userId
     * @param warehouseCode
     * @return
     */
    WarehouseRole findByUserIdAndWarehouseCode(String userId, String warehouseCode);

    /**
     * 根据用户id和仓库编码删除仓库角色
     *
     * @param userId
     * @param warehouseCode
     */
    void deleteAllByUserIdAndWarehouseCode(String userId, String warehouseCode);

    /**
     * 根据仓库编码删除仓库角色
     *
     * @param warehouseCode
     */
    void deleteAllByWarehouseCode(String warehouseCode);

    /**
     * 根据用户id删除仓库角色
     *
     * @param userId
     */
    void deleteAllByUserId(String userId);
}
