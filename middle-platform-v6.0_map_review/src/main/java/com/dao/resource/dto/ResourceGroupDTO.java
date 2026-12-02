package com.dao.resource.dto;

import com.dao.entity.resource.MemberDTO;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class ResourceGroupDTO {
    /**
     * 资源组Id
     */
    private String groupId;

    /**
     * 资源组成员
     */
    private List<String> members;

    /**
     * 优先级
     */
    private Map<String, MemberDTO> priority;
}
