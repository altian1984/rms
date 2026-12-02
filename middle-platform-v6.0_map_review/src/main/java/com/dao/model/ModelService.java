package com.dao.model;



import com.dao.common.log.RMSLogService;
import com.dao.memory.CommonSiteMemoryManager;
import com.dao.translate.I18nService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import java.util.List;

@Slf4j
@Service
public class ModelService {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private Model3DRepository model3DRepository;

    @Autowired
    private Scene3DRepository scene3DRepository;

    @Autowired
    private CommonSiteMemoryManager commonSiteMemoryManager;

    @Autowired
    private I18nService i18nService;

    public Model3D uploadStageModel(Model3D model){
        return model3DRepository.save(model);
    }

    public Model3D getModel3DById(String id){
        return model3DRepository.findById(id).orElse(null);
    }

    public void deleteStageModelById(String id){
        model3DRepository.deleteById(id);
    }

    public List<Model3D> getModel3DBySiteId(Integer siteId){
        return model3DRepository.findAllBySiteId(siteId);
    }

    public Scene3D addScene3D(Scene3D scene3D){
        return scene3DRepository.save(scene3D);
    }

    public void deleteModelFromStage(Integer siteId,String id,String mapId){
        if(StringUtils.isEmpty(id) && StringUtils.isEmpty(mapId)){
            scene3DRepository.deleteBySiteId(siteId);
        }
        if(!StringUtils.isEmpty(id)){
            scene3DRepository.deleteById(id);
        }
        if(!StringUtils.isEmpty(mapId)){
            scene3DRepository.deleteBySiteIdAndMapId(siteId,mapId);
        }
    }

    public List<Scene3D> getScene3DBySiteId(Integer siteId){
        return scene3DRepository.findAllBySiteId(siteId);
    }

}