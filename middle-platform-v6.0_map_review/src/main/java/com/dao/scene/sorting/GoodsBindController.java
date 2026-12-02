package com.dao.scene.sorting;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SiteIdThreadLocalManager;
import com.dao.common.exception.RMSException;
import com.dao.external.V1.dto.SorterGoodsParamDTO;
import com.dao.util.AssertUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 分拣包裹和投递口绑定关系
 */
@RestController
@Slf4j
@RequestMapping("/dao/goodsBind")
public class GoodsBindController {
    @Autowired
    private GoodsBindService goodsBindService;

    /**
     * 查询分拣包裹绑定关系（分页查询）
     * @return
     */
    @PostMapping(value = "/getAllGoodsBindRelation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<PageResponseData<SorterGoodsRelation>> getAllGoodsBindRelation(@RequestBody GoodsSearchParam goodsSearchParam){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        goodsSearchParam.setSiteId(siteId);
        PageResponseData<SorterGoodsRelation> sorterGoodsRelationByPages = goodsBindService.getSorterGoodsRelationByPages(goodsSearchParam);
        return new ResponseEntity(sorterGoodsRelationByPages, HttpStatus.OK);
    }

    /**
     * 保存包裹和投递口关系
     * @param sorterGoodsRelationList
     * @return
     */
    @PostMapping(value = "/saveGoodsBindRelation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity saveGoodsBindRelation(@RequestBody List<SorterGoodsParamDTO> sorterGoodsRelationList){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        goodsBindService.saveGoodsAndStationRelation(sorterGoodsRelationList, siteId);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 删除包裹和投递口关系
     * @param goodCodes
     * @return
     */
    @PostMapping(value = "/deleteGoodsRelation", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity deleteGoodsRelation(@RequestBody List<String> goodCodes){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        goodsBindService.deleteGoodsRelationByGoodsCode(goodCodes, siteId);
        return new ResponseEntity(HttpStatus.OK);
    }

    /**
     * 根据code获取包裹绑定关系
     * @param goodsCode
     * @return
     */
    @GetMapping(value = "/getGoodsRelationByCode", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SorterGoodsRelation> getGoodsRelationByCode(@RequestParam String goodsCode){
        Integer siteId = SiteIdThreadLocalManager.getSiteId();
        String scene = SiteIdThreadLocalManager.getScene();
        AssertUtils.checkUserSiteAuth(siteId,scene);
        SorterGoodsRelation sorterGoodsRelation = goodsBindService.getSorterGoodsRelationByGoodsCode(goodsCode, siteId);
        if (sorterGoodsRelation == null){
            throw new RMSException(ResultCode.FAILED.getCode(), "platForm.sort.noGoodsBind",goodsCode);
        }
        return new ResponseEntity(sorterGoodsRelation,HttpStatus.OK);
    }
}
