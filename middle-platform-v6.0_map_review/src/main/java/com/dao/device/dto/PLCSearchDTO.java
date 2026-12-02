package com.dao.device.dto;

import lombok.Data;

import java.util.List;
@Data
public class PLCSearchDTO {
    List<String> plcIds;
    List<Integer> address;
}
