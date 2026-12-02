package com.dao.scene.sorting;

import com.dao.entity.common.BaseEntity;
import com.dao.external.V1.dto.RollerType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(value = "DaoSorterGoodsRelation")
@CompoundIndexes(
        {
                @CompoundIndex(name = "DaoSorterGoodsRelationIndexs", def = "{siteId : 1, updateTime : 1, goodsCode : 1}")
        })
public class SorterGoodsRelation extends BaseEntity {
    /**
     * 货物编码
     */
    @Id
    private String goodsCode;

    private Integer siteId;

    /**
     * 投递口
     */
    private String deliveryPort;

    /**
     * 货物长
     */
    private String length;

    /**
     * 货物宽
     */
    private String width;

    /**
     * 货物高
     */
    private String high;

    /**
     * 滚筒类型
     */
    private RollerType rollerType;
}
