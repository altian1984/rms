package com.dao.station;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StationTypeDTO {

    private String label;

    private String description;

    private boolean supportStatus = true;

    private Map<String,StationTypeParam> params;

    private Map<String,StationTypeParam> bindParams;

    @Data
    public static class StationTypeParam{
        String label;

        String type;

        Boolean isRequired;

        String description;

        Map<String,Map<String,String>> options;

        Object defaultValue;
    }

    public StationTypeParam build(){
        return new StationTypeParam();
    }
}
