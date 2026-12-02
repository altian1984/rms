package com.dao.model;




import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.log.RMSLogService;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 素材库
 */
@RestController
@Slf4j
@RequestMapping("/dao/sourceMaterial")
public class SourceMaterialController {

    private RMSLogService rmsLogService;

    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private SourceMaterialService sourceMaterialService;


    /**
     * 保存素材
     * @param sourceMaterial
     * @return
     */
    @PostMapping("/saveSourceMaterial")
    public ResponseEntity<SourceMaterial> saveSourceMaterial(@RequestBody SourceMaterial sourceMaterial){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        sourceMaterial.setSiteId(siteId);
        return new ResponseEntity<>(sourceMaterialService.saveSourceMaterial(sourceMaterial),HttpStatus.OK);
    }

    /**
     * 批量保存素材
     * @param sourceMaterials
     * @return
     */
    @PostMapping("/saveSourceMaterials")
    public ResponseEntity<List<SourceMaterial>> saveSourceMaterials(@RequestBody List<SourceMaterial> sourceMaterials){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        return new ResponseEntity<>(sourceMaterialService.saveSourceMaterials(siteId,sourceMaterials),HttpStatus.OK);
    }

    /**
     * 删除素材
     * @param ids
     * @return
     */
    @GetMapping("/deleteSourceMaterials")
    public ResponseEntity deleteSourceMaterials(@RequestParam List<String> ids){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        sourceMaterialService.deleteSourceMaterials(ids);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 获取所有的3D模型
     * @param
     * @return
     */
    @GetMapping("/getAllSourceMaterials")
    public ResponseEntity<List<SourceMaterial>> getAllSourceMaterials(@RequestParam(required = false) String type){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        return new ResponseEntity(sourceMaterialService.getSourceMaterials(siteId,type),HttpStatus.OK);
    }

    /**
     * 获取3D模型详情
     * @param
     * @return
     */
    @GetMapping("/getSourceMaterial")
    public ResponseEntity<SourceMaterial> getSourceMaterial(@RequestParam String id){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        return new ResponseEntity(sourceMaterialService.getSourceMaterial(id),HttpStatus.OK);
    }
}
