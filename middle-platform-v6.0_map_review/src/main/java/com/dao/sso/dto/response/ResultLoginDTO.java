package com.dao.sso.dto.response;

import com.dao.dto.base.ResultDTO;
import lombok.Data;

@Data
public class ResultLoginDTO extends ResultDTO {

    private String authorization;
}
