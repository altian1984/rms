package com.dao.task.entity;


import com.dao.resource.entity.AppointResource;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskCriterion implements Serializable {

    private static final long serialVersionUID = 1L;
    //等待小车可以接受的任务类型
    private List<String> vehicleTaskTypes;
    //等待小车可以接受的资源
    private List<AppointResource> appointResources;
}
