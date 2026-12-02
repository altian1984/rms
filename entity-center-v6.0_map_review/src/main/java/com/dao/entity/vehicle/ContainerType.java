package com.dao.entity.vehicle;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ContainerType {

    private String code;

    //容器大小,支持的载具数量
    private Integer size;

    private Integer width;

    private Integer length;

    /**
     * 容器载具是否支持堆叠
     */
    private Boolean canPileUp = false;

    //容器支持载具
    private List<String> supportLoadType;

    public int getSize(){
        if(size == null){
            return 0;
        }
        return size;
    }
}
