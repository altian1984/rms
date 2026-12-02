package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class TaskUseParamDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 资源使用次数统计
     */
    private Map<String, Map<String, List<String>>> executeParamsCount = new NullSafeConcurrentMap<>();

    /**
     * pipeline可能占用资源
     */
    private Map<String, Map<String,List<String>>> pipelineParamsCount = new NullSafeConcurrentMap<>();

    private Map<String, Map<String, List<String>>> executeResourceCount = new HashMap<>();

    private Map<String, Map<String, List<String>>> pipelineResourceCount = new HashMap<>();
}
