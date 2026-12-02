package com.dao.sso.controller.manage;

import com.dao.interceptor.UserLoginToken;
import com.dao.sso.constant.MqManageConstant;
import com.dao.sso.entity.MQModelEntity;
import com.dao.sso.service.MqModelService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@UserLoginToken
@RequestMapping(value = MqManageConstant.COMMON_PATH)
public class MqModelController {

    @Autowired
    private MqModelService modelService;

    /**
     * 添加权限模板
     * @param modelName
     * @return
     */
    @RequestMapping(value = "/addModule", method = RequestMethod.POST)
    public Map<String, Object> addModel(@RequestParam(value = "moduleName") String modelName){
        return modelService.insert(modelName);
    }

    /**
     * 删除权限模板
     * @param modelId
     * @return
     */
    @RequestMapping(value = "/deleteModule", method = RequestMethod.POST)
    public Map<String, Object> deleteModel(@RequestParam(value = "moduleId") String modelId){
        return modelService.delete(modelId);
    }

    /**
     * 查询权限模板（可以查询所有或者是根据模板查询某一条）
     * @return
     */
    @RequestMapping(value = "/queryModel", method = RequestMethod.GET)
    public List<MQModelEntity> queryModel(@RequestParam(value = "id", required = false)String id){
        return  modelService.query(id);
    }

    /**
     * 更新权限模板
     * @param modelName
     * @return
     */
    @RequestMapping(value = "/updateModel", method = RequestMethod.POST)
    public Map<String, Object> updateModel(@RequestParam(value = "modelName") String modelName,
                                           @RequestParam(value = "modelId") String modelId){
        return modelService.update(modelId, modelName);
    }

}
