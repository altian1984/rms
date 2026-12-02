package com.dao.scene.sorting;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface SorterGoodsRelationRepository extends MongoRepository<SorterGoodsRelation, String> {
    List<SorterGoodsRelation> findAllBySiteId(Integer siteId);

    void deleteAllBySiteIdAndGoodsCodeIn(Integer siteId, List<String> goodsCodeList);

    SorterGoodsRelation findBySiteIdAndGoodsCode(Integer siteId, String goodsCode);
}
