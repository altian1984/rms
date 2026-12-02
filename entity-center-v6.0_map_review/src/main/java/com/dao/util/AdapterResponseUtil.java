package com.dao.util;


import com.dao.dto.adapter.vehicle.AdapterResponseDTO;

/**
 * @author Jie.Tan
 * @date 2022/5/24 5:52 PM
 */
public class AdapterResponseUtil {

    public static AdapterResponseDTO getTaskSuccessResponse() {
        AdapterResponseDTO adapterResponseDTO = new AdapterResponseDTO();
        adapterResponseDTO.setCode(0);
        return adapterResponseDTO;
    }

    public static AdapterResponseDTO getTaskErrorResponse(String errorMsg) {
        AdapterResponseDTO adapterResponseDTO = new AdapterResponseDTO();
        adapterResponseDTO.setCode(-1);
        adapterResponseDTO.setMessage(errorMsg);
        return adapterResponseDTO;
    }

}
