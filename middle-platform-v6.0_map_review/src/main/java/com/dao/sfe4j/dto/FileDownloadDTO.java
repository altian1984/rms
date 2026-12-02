package com.dao.sfe4j.dto;

import com.dao.util.DateUtil;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FileDownloadDTO {

    private String name;

    private String desc;

    private Integer siteId;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime startTime;

    @JsonFormat(pattern = DateUtil.NORMAL_DATE_TIME_PATTERN)
    private LocalDateTime endTime;

    private List<String> taskIds;

    private List<String> vehicleCodes;

    private List<String> deviceCodes;

    private List<String> loadCodes;

    private List<String> jarMessages;

    private boolean infoMessage = true;

    private boolean debugMessage = true;

    private boolean traceMessage = true;

    private boolean playback = true;

}
