package com.dao.vehicle;

import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.entity.vehicle.VehicleToolingModel;
import com.dao.util.AssertUtils;
import com.dao.vehicle.service.VehicleToolingModelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 小车工装模型
 *
 * @author wallen
 * @date 2024/5/9 14:22
 */
@RestController
@Slf4j
@RequestMapping("/dao/vehicle/tooling/model")
public class VehicleToolingModelController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private VehicleToolingModelService vehicleToolingModelService;

    /**
     * 工装模型列表
     */
    @GetMapping("/list")
    public ResponseEntity<ResultDTO<List<VehicleToolingModel>>> list() {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ResultDTO<List<VehicleToolingModel>> result = vehicleToolingModelService.list(siteId);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "新增工装模型接口出错:[{}]", e.getMessage());
        }
    }

    /**
     * 新增工装模型
     *
     * @param vehicleToolingModel
     * @return
     */
    @PostMapping("/save")
    public ResponseEntity<ResultDTO<Object>> save(@RequestBody VehicleToolingModel vehicleToolingModel) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ResultDTO<Object> result = vehicleToolingModelService.save(siteId, vehicleToolingModel);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "保存工装模型接口出错:[{}]", e.getMessage());
        }
    }

    /**
     * 删除工装模型
     *
     * @param id
     * @return
     */
    @DeleteMapping("/delete")
    public ResponseEntity<ResultDTO<Object>> delete(@RequestBody String id) {
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        try {
            ResultDTO<Object> result = vehicleToolingModelService.delete(siteId, id);
            return new ResponseEntity<>(result, HttpStatus.OK);
        } catch (Exception e) {
            throw new RMSException(ResultCode.FAILED.getCode(), "新增工装模型接口出错:[{}]", e.getMessage());
        }
    }
}
