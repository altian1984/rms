package com.dao.dto.simulator.general.common;

import com.google.gson.annotations.Expose;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * @author wallen
 * @date 2022/11/23 16:57
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GeneralPosition2d {
    /**
     * [m], x-position
     * required
     */
    @Expose
    private Float x;
    /**
     * [m], y-position
     * required
     */
    @Expose
    private Float y;
}
