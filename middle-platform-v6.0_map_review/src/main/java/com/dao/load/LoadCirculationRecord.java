package com.dao.load;

import com.dao.entity.common.BaseEntity;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoLoadCirculationRecord")
@CompoundIndexes(
        {
                @CompoundIndex(name = "loadRecordIndexs", def = "{siteId : 1,taskId : 1,vehicleCode : 1,loadCode : 1 }")
        })
public class LoadCirculationRecord extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;
    //关联任务id
    private String taskId;
//    //关联任务id
//    private Integer stepId;
    //载具id
    private String loadCode;
    //载具类型
    private String loadType;
    //载具类型名称
    @Transient
    private String loadTypeName;
    //关联任务id
    private Integer siteId;
    //小车id
    private String vehicleCode;
    //小车id
    private String vehicleType;
    //小车规格
    private String vehicleModel;
    //来源货位 类型
    private String sourceType;
    //来源货位 code
    private String sourceCode;
    //目标 类型
    private String targetType;
    //目标 code
    private String targetCode;
    //发生点位
    private String locationId;
    //运单号
    private String orderCode;


}
