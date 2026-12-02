package com.dao.entity.adapter;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * @author Jie.Tan
 * @date 2024/12/5 17:22
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "DaoAdapterScript")
public class AdapterScript {

    @Id
    private String id;

    /**
     * 编码
     */
    private String code;


    /**
     * 内容
     */
    private String content;


    /**
     * 更新时间
     */
    private Long updateTime;

    /**
     * 车型
     */
    private String vehicleType;

}
