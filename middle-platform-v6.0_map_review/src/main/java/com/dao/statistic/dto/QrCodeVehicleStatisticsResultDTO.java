package com.dao.statistic.dto;

import com.dao.statistic.entity.QrCodeReport;
import lombok.Data;

@Data
public class QrCodeVehicleStatisticsResultDTO {
    //二维码code
    private String vehicleCode;
    //轻微偏移
    private long slightDeviation;
    //一般偏移
    private long generalDeviation;
    //严重偏移
    private long seriousDeviation;
    //丢码次数
    private long throwCodeNum;
    //错码次数
    private long errorCodeNum;
    //偏移码数
    private long deviatioCode;
    //丢码码数
    private long dropoutCode;
    //错码码数
    private long errorCode;


    public static QrCodeVehicleStatisticsResultDTO parseDTO(QrCodeReport qrCodeReport){
        if(qrCodeReport == null) return null;
        QrCodeVehicleStatisticsResultDTO dto = new QrCodeVehicleStatisticsResultDTO();
        dto.setVehicleCode(qrCodeReport.getVehicleCode());
        dto.setSlightDeviation(qrCodeReport.getSlightDeviation());
        dto.setGeneralDeviation(qrCodeReport.getGeneralDeviation());
        dto.setSeriousDeviation(qrCodeReport.getSeriousDeviation());
        dto.setThrowCodeNum(qrCodeReport.getThrowCodeNum());
        dto.setErrorCodeNum(qrCodeReport.getErrorCodeNum());
        dto.setDeviatioCode(qrCodeReport.getDeviationCode());
        dto.setDropoutCode(qrCodeReport.getDropoutCode());
        dto.setErrorCode(qrCodeReport.getErrorCode());
        return dto;
    }
}
