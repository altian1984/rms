package com.dao.resource.dto;

import com.dao.entity.action.ParamType;
import lombok.Data;

import java.util.List;

@Data
public class ResourceTypeDTO {
    /**
     * 组名
     */
    private String name;

    /**
     * 资源类型
     */
    private String resourceType;

    /**
     * 需要被绑定的资源
     */
    private List<ResourceTypeDTO> needBindResource;

    private List<BindDataDTO> bindData;
}
