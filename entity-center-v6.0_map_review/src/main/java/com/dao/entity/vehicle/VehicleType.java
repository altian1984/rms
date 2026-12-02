package com.dao.entity.vehicle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * 小车模型
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoVehicleType")
@CompoundIndexes(
        {
                @CompoundIndex(name = "vehicleTypeIndexs", def = "{siteId : 1, code : 1}")
        })
@Component("VehicleType")
public class VehicleType implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private String code;

    private Integer siteId;

    Boolean isReadOnly = true; //用户是否只读

    Boolean isUserVisible = true;//用户是否可见

    private String name;

    private String key;

    String vehicleConnectType; // 适配器连接方式

    //锁格方式
    private String lockStrategy;

    //支持场景
    private List<String> supportScene;

    private Map<String, String> otherInfo;

    //前端用
    private String category;

    /**
     * 是否允许旋转
     */
    private Boolean allowTurn = true;

    /**
     * 是否预制
     */
    private boolean predefined = false;

    public static String createId(Integer siteId,String code){
        return "S_"+siteId+"_T_"+code;
    }
}
