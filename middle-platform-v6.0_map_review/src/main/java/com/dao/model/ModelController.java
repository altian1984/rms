package com.dao.model;




import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.dto.base.ResultDTO;
import com.dao.translate.I18nService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * 3D模型接口
 */
@RestController
@Slf4j
@RequestMapping("/dao/model")
public class ModelController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private ModelService modelService;

    @Autowired
    private I18nService i18nService;


    /**
     * 保存3D模型
     * @param model
     * @return
     */
    @PostMapping("/uploadStageModel")
    public ResponseEntity<ResultDTO> uploadStageModel(@RequestBody Model3D model){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        model.setSiteId(siteId);
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        resultDTO.setData(modelService.uploadStageModel(model));
        return new ResponseEntity<>(resultDTO,HttpStatus.OK);
    }

    /**
     * 删除3D模型
     * @param id
     * @return
     */
    @GetMapping("/deleteStageModelById")
    public ResponseEntity deleteStageModelById(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        modelService.deleteStageModelById(id);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取所有的3D模型
     * @param
     * @return
     */
    @GetMapping("/getAllStageModels")
    public ResponseEntity<ResultDTO> getAllStageModels(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        resultDTO.setData(modelService.getModel3DBySiteId(siteId));
        return new ResponseEntity(resultDTO,HttpStatus.OK);
    }

    /**
     * 根据ID获取模型数据
     * @param id
     * @return
     */
    @GetMapping("/getStageModelById")
    public ResponseEntity<ResultDTO> getStageModelById(@RequestParam String id){
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        resultDTO.setData(modelService.getModel3DById(id));
        return new ResponseEntity(resultDTO,HttpStatus.OK);
    }

    /**
     * 将模型添加到3D场景中
     * @param
     * @return
     */
    @PostMapping("/addModelToStage")
    public ResponseEntity<ResultDTO> addModelToStage(@RequestBody Scene3D scene3D){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        scene3D.setSiteId(siteId);
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        resultDTO.setData(modelService.addScene3D(scene3D));
        return new ResponseEntity(resultDTO,HttpStatus.OK);
    }

    /**
     * 将3D模型从场景中删除
     * @param
     * @return
     */
    @GetMapping("/deleteModelFromStage")
    public ResponseEntity deleteModelFromStage(@RequestParam(required = false) String id,@RequestParam(required = false) String mapId){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        modelService.deleteModelFromStage(siteId,id,mapId);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取所有的3D模型
     * @param
     * @return
     */
    @GetMapping("/getAllModels")
    public ResponseEntity<ResultDTO> getAllModels(){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        ResultDTO resultDTO = new ResultDTO();
        resultDTO.setCode("0");
        resultDTO.setData(modelService.getScene3DBySiteId(siteId));
        return new ResponseEntity(resultDTO,HttpStatus.OK);
    }
}
