package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.Map;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class StationProxyExpression {

    @Id
    private String id;

    private String name;

    private String expression;

    private Map<String,Object> params;
}
