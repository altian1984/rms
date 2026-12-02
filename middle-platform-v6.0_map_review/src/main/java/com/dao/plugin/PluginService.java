package com.dao.plugin;

import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemory;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.scene.custom.CustomResourceService;
import com.dao.util.Constant;
import com.dao.util.SpringUtil;
import com.dao.util.Util;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.lang.reflect.Method;
import java.util.*;

/**
 * 插件功能管理
 */
@Component
@Slf4j
public class PluginService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private PluginProgramRepository pluginProgramRepository;

    /**
     * 保存插件功能
     * @param siteId
     * @param pluginPrograms
     * @return
     */
    public List<PluginProgram> savePluginPrograms(Integer siteId,List<PluginProgram> pluginPrograms){
        List<PluginProgram> results = new ArrayList<>();
        if(!CollectionUtils.isEmpty(pluginPrograms)){
            CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(siteId);
            for(PluginProgram pluginProgram : pluginPrograms){
                if(pluginProgram.getProgramCode() != null && pluginProgram.getPluginCode() != null){
                    String id = Util.createId(siteId,pluginProgram.getProgramCode());
                    pluginProgram.setId(id);
                    pluginProgram.setSiteId(siteId);
                    PluginProgram result = pluginProgramRepository.save(pluginProgram);
                    PluginProgram memory = commonSiteMemory.getPluginProgramMap().get(result.getProgramCode());
                    if(result.getDisabled()){
                        if(memory != null && memory.getPluginCode().equals(result.getPluginCode())){
                            commonSiteMemory.getPluginProgramMap().remove(result.getProgramCode());
                        }
                    }else{
                        commonSiteMemory.getPluginProgramMap().put(result.getProgramCode(),pluginProgram);
                    }
                    results.add(result);
                }
            }
        }
        return results;
    }

    public List<PluginProgram> getAllPluginPrograms(Integer siteId){
        return pluginProgramRepository.findBySiteId(siteId);
    }

    public void deletePluginProgramsByIds(List<String> ids){
        if(!CollectionUtils.isEmpty(ids)){
            Iterable<PluginProgram> pluginPrograms = pluginProgramRepository.findAllById(ids);
            Iterator<PluginProgram> programIterator = pluginPrograms.iterator();
            while (programIterator.hasNext()){
                PluginProgram pluginProgram = programIterator.next();
                CommonSiteMemory commonSiteMemory = commonSiteMemoryManager.getSiteMemory(pluginProgram.getSiteId());
                commonSiteMemory.getPluginProgramMap().remove(pluginProgram.getProgramCode());
                pluginProgramRepository.delete(pluginProgram);
            }
        }
    }

    public Map<String,Map<String,PluginProgram>> getAllPluginProgram(Integer siteId){
        List<PluginProgram> pluginPrograms = getAllPluginPrograms(siteId);
        Map<String,Map<String,PluginProgram>> pluginMap = new HashMap<>();
        for(PluginProgram pluginProgram : pluginPrograms){
            Map<String,PluginProgram> pluginProgramMap = pluginMap.get(pluginProgram.getProgramCode());
            if(pluginProgramMap == null){
                pluginProgramMap = new HashMap<>();
            }
            pluginProgramMap.put(pluginProgram.getPluginCode(),pluginProgram);
            pluginMap.put(pluginProgram.getProgramCode(),pluginProgramMap);
        }
        Map<String, CustomResourceService> customResourceServiceMap = SpringUtil.getApplicationContext().getBeansOfType(CustomResourceService.class);
        for(Method method : CustomResourceService.class.getMethods()){
            String name = method.getName();
            Map<String,PluginProgram> pluginProgramMap = pluginMap.get(name);
            if(pluginProgramMap == null){
                pluginProgramMap = new HashMap<>();
            }
            for(String pluginCode : customResourceServiceMap.keySet()){
                if(pluginCode.equals("abstractResourceService") || pluginCode.equals(Constant.CUSTOM_TASK+Constant.NORMAL)){
                    continue;
                }
                if(pluginProgramMap.get(pluginCode) == null){
                    PluginProgram pluginProgram = new PluginProgram();
                    pluginProgram.setPluginCode(pluginCode);
                    pluginProgram.setProgramCode(name);
                    pluginProgramMap.put(pluginCode,pluginProgram);
                }
            }
            pluginMap.put(name,pluginProgramMap);
        }
        return pluginMap;
    }
}
