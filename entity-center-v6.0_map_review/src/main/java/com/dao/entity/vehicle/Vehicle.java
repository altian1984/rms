package com.dao.entity.vehicle;

import com.dao.dto.adapter.vehicle.VehicleBaseDTO;
import com.dao.entity.vehicle.status.RegisterStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoVehicle")
public class Vehicle extends VehicleBaseDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

//    /**
//     * 是否手动（原先） 是否自动分车  自动选择车辆
//     */
//    private Boolean autoChooseVehicle = true;

    /**
     * 是否高温告警中
     */
    private Boolean isHighTemperature = false;

    /**
     * 是否自动充电
     */
    private Boolean autoCharge = true;

    /**
     * 维护
     */
    private Boolean maintain = false;

    /**
     * 是否注册
     */
    private Boolean register = false;

    private RegisterStatus registerStatus;

    //小车动作状态-顶升/清扫等
    private Integer statusFlag;

    //是否是模拟车
    private Boolean isSimulator;

    /**
     * 品牌
     */
    private String brand;

    //是否可潜伏
    //private Boolean isLatent = true;

    private Long lastTime;

    private Long timeStamp;

    private VehicleBaseInfo baseInfo;
    /**
     * 支持的载具规格
     */
    //private List<String> supportLoadModels;

    //发现方式
    private String findType;

    //发现参数
    private Map<String,String> findParams;

    private String adapterType;
}