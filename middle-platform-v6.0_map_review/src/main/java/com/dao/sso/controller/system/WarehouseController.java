package com.dao.sso.controller.system;

import com.dao.common.SpringDataPageable;
import com.dao.common.dto.PageResponseDTO;
import com.dao.interceptor.UserLoginToken;
import com.dao.sso.controller.BaseController;
import com.dao.dto.base.ResultDTO;
import com.dao.sso.dto.request.WarehouseRequestDTO;
import com.dao.sso.dto.response.WarehouseDTO;
import com.dao.sso.entity.Warehouse;
import com.dao.sso.service.WarehouseService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

/**
 * @author zhuyc
 * @description: 仓库操作controller
 * @date 2019-09-29 15:00
 */
@CrossOrigin(origins = "*")
@UserLoginToken
@RestController
@RequestMapping("/dao/sso/warehouse")
public class WarehouseController extends BaseController {

    @Autowired
    private WarehouseService warehouseService;

    /**
     * 添加仓库
     *
     * @param warehouse
     * @return
     */
    @PostMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String addWarehouse(@RequestBody Warehouse warehouse) {
        ResultDTO resultDTO = failedResult();

        if (null != warehouse) {
            resultDTO = warehouseService.addWarehouse(warehouse);
        }

        return toJson(resultDTO);
    }

    /**
     * 修改仓库
     *
     * @param warehouse
     * @return
     */
    @PutMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String updateWarehouse(@RequestBody Warehouse warehouse) {
        ResultDTO resultDTO = failedResult();

        if (null != warehouse) {
            resultDTO = warehouseService.modifyWarehouse(warehouse);
        }

        return toJson(resultDTO);
    }

    /**
     * 分页查询仓库列表
     *
     * @param warehouseRequestDTO
     * @return
     */
    @GetMapping(value = "/pageList", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getWarehouseListForPage(WarehouseRequestDTO warehouseRequestDTO) {
        ResultDTO result = failedResult();
        PageResponseDTO<WarehouseDTO> pageResponseDTO = null;
        SpringDataPageable pageable = getPageable();
        if (null != warehouseRequestDTO) {
            Page<WarehouseDTO> page = warehouseService.getWarehouseListForPage(pageable, warehouseRequestDTO);
            pageResponseDTO = getPageObject(pageable, page);
            return toJson(pageResponseDTO);
        }
        return toJson(result);
    }

    /**
     * 获取当前用户的所有仓库
     *
     * @return
     */
    @GetMapping(value = "/list", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String getAllWarehouseListByCurrentUser() {
        return toJson(warehouseService.getAllWarehouseListByCurrentUser());
    }

    /**
     * 删除仓库
     *
     * @param id
     * @return
     */
    @DeleteMapping(value = "", produces = MediaType.APPLICATION_JSON_UTF8_VALUE)
    public String deleteWarehouse(String id) {
        ResultDTO resultDTO = failedResult();
        if (StringUtils.isNotBlank(id)) {
            resultDTO = warehouseService.deleteWarehouse(id);
        }
        return toJson(resultDTO);
    }
}
