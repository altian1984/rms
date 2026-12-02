package com.dao.scene.sorting;

import com.dao.common.PageResponseData;
import com.dao.common.ResultCode;
import com.dao.common.SpringDataPageable;
import com.dao.common.exception.RMSException;
import com.dao.common.log.RMSLogService;
import com.dao.external.V1.dto.SorterGoodsParamDTO;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections.CollectionUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
public class GoodsBindService {
    private RMSLogService rmsLogService;
    @Autowired
    void initLog(RMSLogService rmsLogService) {
        rmsLogService.setLog(log);
        this.rmsLogService = rmsLogService;
    }

    @Autowired
    private SorterGoodsRelationRepository sorterGoodsRelationRepository;

    @Autowired
    private MongoTemplate mongoTemplate;

    /**
     * 保存分拣包裹和投递口的关系
     * @param sorterGoodsParamDTOList
     * @param siteId
     */
    public void saveGoodsAndStationRelation(List<SorterGoodsParamDTO> sorterGoodsParamDTOList, Integer siteId){
        if (CollectionUtils.isEmpty(sorterGoodsParamDTOList)){
            return;
        }
        List<SorterGoodsRelation> sorterGoodsRelationList = new ArrayList<>();
        SorterGoodsRelation sorterGoodsRelation;
        for (SorterGoodsParamDTO sorterGoodsParamDTO : sorterGoodsParamDTOList){
            sorterGoodsRelation = new SorterGoodsRelation();
            sorterGoodsRelation.setSiteId(siteId);
            sorterGoodsRelation.setGoodsCode(sorterGoodsParamDTO.getGoodsCode());
            sorterGoodsRelation.setHigh(sorterGoodsParamDTO.getHigh());
            sorterGoodsRelation.setLength(sorterGoodsParamDTO.getLength());
            sorterGoodsRelation.setWidth(sorterGoodsParamDTO.getWidth());
            sorterGoodsRelation.setDeliveryPort(sorterGoodsParamDTO.getDeliveryPort());
            sorterGoodsRelation.setRollerType(sorterGoodsParamDTO.getRollerType());
            sorterGoodsRelation.setCreatedByUser(sorterGoodsParamDTO.getCreatedByUser());
            sorterGoodsRelation.setCreateTime(sorterGoodsParamDTO.getCreateTime());
            sorterGoodsRelation.setUpdatedByUser(sorterGoodsParamDTO.getUpdatedByUser());
            sorterGoodsRelation.setUpdateTime(sorterGoodsParamDTO.getUpdateTime());
            sorterGoodsRelationList.add(sorterGoodsRelation);
        }
        sorterGoodsRelationRepository.saveAll(sorterGoodsRelationList);
    }

    /**
     * 查询分拣包裹和投递口的关系
     * @param siteId
     * @return
     */
    public List<SorterGoodsRelation> getSorterGoodsRelationBySiteId(Integer siteId){
        return sorterGoodsRelationRepository.findAllBySiteId(siteId);
    }

    /**
     * 批量删除货物和投递口的绑定关系
     * @param goodsCodes
     */
    public void deleteGoodsRelationByGoodsCode(List<String> goodsCodes,Integer siteId){
        sorterGoodsRelationRepository.deleteAllBySiteIdAndGoodsCodeIn(siteId, goodsCodes);
    }

    /**
     * 根据包裹编码获取关联关系
     * @param goodsCode
     * @return
     */
    public SorterGoodsRelation getSorterGoodsRelationByGoodsCode(String goodsCode, Integer siteId){
        return sorterGoodsRelationRepository.findBySiteIdAndGoodsCode(siteId, goodsCode);
    }

    public PageResponseData<SorterGoodsRelation> getSorterGoodsRelationByPages(GoodsSearchParam goodsSearchParam){
        Query query = goodsSearchParam.buildQuery();
        SpringDataPageable pageable = new SpringDataPageable();
        //开始页
        pageable.setPageNumber(goodsSearchParam.getCurrent());
        if (!goodsSearchParam.pageSizeCheck()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "页面参数异常，请调整每页显示记录条数");
        }
        //每页条数
        pageable.setPageSize(goodsSearchParam.getSize());
        //查询出一共的条数
        Long total = mongoTemplate.count(query, SorterGoodsRelation.class);
        Integer totalPage;
        if (total % goodsSearchParam.getSize() == 0) {
            totalPage = total.intValue() / goodsSearchParam.getSize();
        } else {
            totalPage = total.intValue() / goodsSearchParam.getSize() + 1;
        }
        //查询
        List<SorterGoodsRelation> list = mongoTemplate.find(query.with(pageable), SorterGoodsRelation.class);
        PageResponseData<SorterGoodsRelation> pageResponseData = new PageResponseData<>();
        pageResponseData.setContent(list, goodsSearchParam.getCurrent(), goodsSearchParam.getSize(), total.intValue(), totalPage);
        return pageResponseData;
    }
}
