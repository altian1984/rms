package com.dao.entity.adapter;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author Jie.Tan
 * @date 2022/5/24 3:46 PM
 */
@NoArgsConstructor
@Data
public class CommandParseDetailInfo {

    private Integer code;
    private Integer finishCode;
    private byte[] messageBody;
}
