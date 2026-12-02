package com.dao.task.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoTaskModel")
public class TaskModel {

    @Id
    private String id;

    //任务模式
    private String taskModelCode;

    private String taskModelName;

    private List<TaskUnit> taskUnits;
}
