package com.dao.sso.service;

import com.dao.common.SpringDataPageable;
import com.dao.interceptor.UserThreadLocalManager;
import com.dao.sso.constant.ConfigConstant;
import com.dao.sso.constant.MessageConstant;
import com.dao.sso.constant.StatusConstant;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.WarehouseRequestDTO;
import com.dao.sso.dto.response.WarehouseDTO;
import com.dao.sso.entity.Warehouse;
import com.dao.sso.entity.WarehouseRole;
import com.dao.sso.repository.WarehouseRepository;
import com.dao.sso.repository.WarehouseRoleRepository;
import com.dao.util.PropertyUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * @author zhuyc
 * @description: 仓库操作service
 * @date 2019-09-29 15:00
 */
@Service
public class WarehouseService {

    @Autowired
    private WarehouseRepository warehouseRepository;

    @Autowired
    private WarehouseRoleRepository warehouseRoleRepository;

    @Autowired
    MongoTemplate template;

    /**
     * 添加仓库
     *
     * @param warehouse
     * @return
     */
    public ResultDTO addWarehouse(Warehouse warehouse) {
        ResultDTO result = new ResultDTO();

        if (StringUtils.isBlank(warehouse.getCode()) || StringUtils.isBlank(warehouse.getName())) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        //查询是否存在相同的仓库编码
        Warehouse w = warehouseRepository.findByCode(warehouse.getCode());
        if (null == w) {
            warehouseRepository.save(warehouse);
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        } else {
            //该系统下存在相同的仓库编码
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.WAREHOUSE_CODE_IS_EXIST));
        }

        return result;
    }

    /**
     * 修改仓库
     *
     * @param warehouse
     * @return
     */
    public ResultDTO modifyWarehouse(Warehouse warehouse) {
        ResultDTO result = new ResultDTO();

        Warehouse w = warehouseRepository.findWarehouseById(warehouse.getId());
        if (null == w) {
            //该仓库不存在
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.WAREHOUSE_NOT_EXIST));
            return result;
        }

        if (StringUtils.isBlank(warehouse.getCode()) || StringUtils.isBlank(warehouse.getName())) {
            //参数必填
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.PARAMETER_IS_REQUIRED));
            return result;
        }

        //查询是否存在相同的仓库编码
        Warehouse existWarehouse = warehouseRepository.findByIdNotAndCode(warehouse.getId(), warehouse.getCode());
        if (null == existWarehouse) {
            w.setCode(warehouse.getCode());
            w.setName(warehouse.getName());
            w.setDescription(warehouse.getDescription());
            w.setUpdatedByUser(UserThreadLocalManager.getUserName());
            w.setUpdateTime(LocalDateTime.now());
            warehouseRepository.save(w);
            result.setCode(StatusConstant.SUCCESS);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        } else {
            //该系统下存在相同的仓库编码
            result.setCode(StatusConstant.FAILED);
            result.setMessage(PropertyUtil.getMessage(MessageConstant.WAREHOUSE_CODE_IS_EXIST));
        }

        return result;
    }

    /**
     * 分页查询仓库列表
     *
     * @return
     */
    public Page<WarehouseDTO> getWarehouseListForPage(SpringDataPageable pageable, WarehouseRequestDTO warehouseRequestDTO) {
        Criteria criteria = new Criteria();
        Query query = new Query();
        //Sort sort = new Sort(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        Sort sort = Sort.by(Sort.Direction.DESC, ConfigConstant.UPDATE_TIME_SORT);
        query.with(sort);

        if (StringUtils.isNotBlank(warehouseRequestDTO.getCode())) {
            criteria.and("code").is(warehouseRequestDTO.getCode());
        }

        if (StringUtils.isNotBlank(warehouseRequestDTO.getName())) {
            criteria.and("name").is(warehouseRequestDTO.getName());
        }

        query.addCriteria(criteria);
        pageable.setSort(sort);
        long count = template.count(query, Warehouse.class);
        List<WarehouseDTO> list = template.find(query.with(pageable), Warehouse.class)
                .stream()
                .map(WarehouseDTO::convertToDTO)
                .collect(Collectors.toList());

        //将集合与分页结果封装
        Page<WarehouseDTO> pagelist = new PageImpl<WarehouseDTO>(list, pageable, count);
        return pagelist;
    }

    /**
     * 获取所有仓库
     *
     * @return
     */
    public List<WarehouseDTO> getAllWarehouseListByCurrentUser() {
        String userId = UserThreadLocalManager.getUser().getId();
        List<String> warehouseCodeList = warehouseRoleRepository.findAllByUserId(userId).stream().map(WarehouseRole::getWarehouseCode).collect(Collectors.toList());
        List<WarehouseDTO> dtoList = warehouseRepository.findAllByCodeInOrderByUpdateTimeDesc(warehouseCodeList).stream()
                .map(WarehouseDTO::convertToDTO)
                .collect(Collectors.toList());

        return dtoList;
    }

    /**
     * 删除仓库
     *
     * @param id
     * @return
     */
    public ResultDTO deleteWarehouse(String id) {
        ResultDTO result = new ResultDTO();

        Warehouse warehouse = warehouseRepository.findWarehouseById(id);
        warehouseRepository.deleteById(id);

        //清除仓库角色表数据
        if (null != warehouse) {
            warehouseRoleRepository.deleteAllByWarehouseCode(warehouse.getCode());
        }

        result.setCode(StatusConstant.SUCCESS);
        result.setMessage(PropertyUtil.getMessage(MessageConstant.SUCCESS));
        return result;
    }
}