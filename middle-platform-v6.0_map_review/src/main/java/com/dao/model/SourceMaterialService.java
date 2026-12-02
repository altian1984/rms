package com.dao.model;


import com.dao.common.log.RMSLogService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.List;

@Slf4j
@Service
public class SourceMaterialService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private SourceMaterialRepository sourceMaterialRepository;

    public SourceMaterial saveSourceMaterial(SourceMaterial sourceMaterial){
        return sourceMaterialRepository.save(sourceMaterial);
    }

    public List<SourceMaterial> saveSourceMaterials(Integer siteId,List<SourceMaterial> sourceMaterials){
        sourceMaterials.forEach(sourceMaterial -> sourceMaterial.setSiteId(siteId));
        return sourceMaterialRepository.saveAll(sourceMaterials);
    }

    public List<SourceMaterial> getSourceMaterials(Integer siteId){
        return sourceMaterialRepository.findAllBySiteId(siteId);
    }

    public List<SourceMaterial> getSourceMaterials(Integer siteId,String type){
        if(StringUtils.isEmpty(type)){
            return sourceMaterialRepository.findAllBySiteId(siteId);
        }else{
            return sourceMaterialRepository.findAllBySiteIdAndType(siteId,type);
        }
    }

    public SourceMaterial getSourceMaterial(String id){
        return sourceMaterialRepository.findById(id).orElse(null);
    }

    public void deleteSourceMaterials(List<String> ids){
        if(!CollectionUtils.isEmpty(ids)){
            ids.forEach(id->{
                sourceMaterialRepository.deleteById(id);
            });
        }
    }
}