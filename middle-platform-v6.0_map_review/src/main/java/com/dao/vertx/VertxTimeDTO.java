package com.dao.vertx;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VertxTimeDTO {
    private Long executeTime;

    private Long lastTime;

    private Long delayTime;

    private Long actualDelayTime;

    private Long maxDelayTime;

    private Long maxDelay;

    private Long maxExecuteTime;

    private Long maxExecute;
}
