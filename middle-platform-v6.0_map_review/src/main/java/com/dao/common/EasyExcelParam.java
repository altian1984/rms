package com.dao.common;

import com.alibaba.excel.metadata.BaseRowModel;
import lombok.Data;
import org.apache.commons.lang3.ObjectUtils;

import java.util.List;
import java.util.Map;

/**
 * @author zhuyc
 * @description: easyExcel参数实体类
 * @date 2019-08-21 11:41
 */
@Data
public class EasyExcelParam {

    /**
     * excel文件名（不带后缀名)
     */
    private String excelName;

    /**
     * excel数据集合
     */
    private Map<String, List<? extends BaseRowModel>> data;

    /**
     * 数据模型类型
     */
    private Class<? extends BaseRowModel> dataModelClazz;

    /**
     * 检查不允许为空的属性
     */
    public boolean isValid() {
        return ObjectUtils.allNotNull(excelName, data, dataModelClazz);
    }
}
