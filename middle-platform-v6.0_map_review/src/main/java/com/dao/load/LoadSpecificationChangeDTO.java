package com.dao.load;

import lombok.Data;

import java.util.List;

@Data
public class LoadSpecificationChangeDTO {
    private List<String> loadIds;
    private String specificationCode;
}
