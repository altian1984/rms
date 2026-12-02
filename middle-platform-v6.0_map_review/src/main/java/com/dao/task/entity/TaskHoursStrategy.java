package com.dao.task.entity;


import com.dao.common.StrategyEntity;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Component;


/**
 * @author wangrifeng
 * @description:
 * @date 2020/05/19
 */

@Data
@Document(collection = "DaoTaskHoursStrategy")
@Component("TaskHoursStrategy")
public class TaskHoursStrategy extends StrategyEntity {
    @Id
    private String id;

    /**
     * 任务参数
     */
    private TaskBaseStrategyValue taskBaseStrategyValue;
}
