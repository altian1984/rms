package com.dao.load;

import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class SimulationLoadParams {

    //开始 载具码
    private Integer startLoadCode;
    private String areaCode;
    //添加载具个数
    private Integer loadNum;
    private Integer siteId;
    private SimulationLoadAddtionMode mode; //0 增量
    //添加载具规格
    private String loadSpecificationCode;
    //载具角度
    private Integer angle;
    //绑定储位组
    private List<String> bindStorageGroupList;

    private Map<String, String> additional;
    //绑定储位组
//    private String bindStorageGroupName;

}
