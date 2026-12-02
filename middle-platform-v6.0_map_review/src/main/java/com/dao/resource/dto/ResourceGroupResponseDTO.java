package com.dao.resource.dto;

import com.dao.entity.resource.ResourceGroup;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ResourceGroupResponseDTO {
    /**
     * 保存失败的资源
     */
    private List<ResourceGroup> canNotSaveResource;

    /**
     * 已经保存的资源
     */
    private List<ResourceGroup> savedSaveResource;
}
