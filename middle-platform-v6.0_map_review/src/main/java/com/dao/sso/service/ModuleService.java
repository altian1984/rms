package com.dao.sso.service;

import com.dao.sso.entity.Module;
import com.dao.sso.repository.ModelRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/08/07
 */
@Service
public class ModuleService {

    @Autowired
    private ModelRepository modelRepository;

    /**
     * 查询全部
     * @return
     */
    public List<Module> getAllModule() {
        List<Module> moduleList = modelRepository.findAll();
        if (moduleList == null) {
            return new ArrayList<>(1);
        }
        return moduleList;
    }

    /**
     * 保存全部,保存前先全部删除
     *
     * @param moduleList
     */
    public void saveAll(List<Module> moduleList) {
        this.deleteAll();
        modelRepository.saveAll(moduleList);
    }

    /**
     * 根据appCode查询全部
     * @param appCodes
     * @return
     */
    public List<Module> getAllByAppCode(List<String> appCodes) {
        List<Module> moduleList = modelRepository.findAllByAppCodeIn(appCodes);
        if (moduleList == null) {
            return new ArrayList<>(1);
        }
        return moduleList;
    }

    /**
     * 删除全部
     */
    public void deleteAll() {
        modelRepository.deleteAll();
    }
}
