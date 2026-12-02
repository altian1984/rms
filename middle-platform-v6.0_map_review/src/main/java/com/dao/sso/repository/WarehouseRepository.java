package com.dao.sso.repository;

import com.dao.sso.entity.Warehouse;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

/**
 * @author zhuyc
 * @description: 仓库操作repository
 * @date 2019-09-29 15:00
 */
public interface WarehouseRepository extends MongoRepository<Warehouse, String> {

    /**
     * 根据id获取仓库
     *
     * @param id
     * @return
     */
    Warehouse findWarehouseById(String id);

    /**
     * 根据code获取仓库
     *
     * @param code
     * @return
     */
    Warehouse findByCode(String code);

    /**
     * 根据id、code获取仓库
     *
     * @param id
     * @param code
     * @return
     */
    Warehouse findByIdNotAndCode(String id, String code);

    /**
     * 根据仓库code集合获取所有仓库并按修改时间降序排序
     *
     * @return
     */
    List<Warehouse> findAllByCodeInOrderByUpdateTimeDesc(List<String> code);
}