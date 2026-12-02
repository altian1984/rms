package com.dao.statistic.entity;


import java.util.HashMap;
import java.util.Map;

/**
 * @author wangrifeng
 * @date 2019/07/08
 */
public class ReportFormConstant {


//    /**
//     * 报表可用的数据源
//     */
//    public static List<FormSourceDTO> FORM_SOURCE_LIST = new ArrayList<>();
//
//    /**
//     * 数据源的详细描述
//     */
//    public static Map<Integer, SourceDescribeDTO> SOURCE_DESCRIBE_MAP = new HashMap<>();

    /**
     * 统计后的数量的字段名
     */
    public final static String COUNT_NAME = "count";

    /**
     * agvId字段的别名
     */
    public final static String AGV_ID = "agvId";

    /**
     * 错误码的别名
     */
    public final static String ERROR_CODE = "errorCode";

//    /**
//     * 错误级别的别名
//     */
//    public final static String ERROR_LEVEL = "CoordinatorErrorDefinition_level";

    /**
     * 错误级别的别名
     */
    public final static String ERROR_LEVEL = "level";

    /**
     * xy的偏移量
     */
    public final static String XY_OFFSET = "XYOffset";

//    /**
//     * 维度值数据字典
//     */
//    public final static Map<String, List<OptionValueDTO>> DIMENSION_DICTIONARY = new HashMap<>();

    /**
     * 偏移角度的别名
     */
    public final static String OFFSET_THETA = "offsetTheta";

    /**
     * 偏移角度的级别
     */
    public static Map<Float, Float> CELL_THETA_GRADE = new HashMap<>();

    /**
     * 偏移距离的级别
     */
    public static Map<Float, Float> CELL_OFFSET_GRADE = new HashMap<>();

    /**
     * 错误等级别的描述
     */
    public static Map<Integer, String> ERROR_LEVEL_DESCRIBE = new HashMap<>();

    static {
        CELL_THETA_GRADE.put(0F, 10F);
        CELL_THETA_GRADE.put(10F, 20F);
        CELL_THETA_GRADE.put(20F, 50F);

        CELL_OFFSET_GRADE.put(0F, 30F);
        CELL_OFFSET_GRADE.put(30F, 60F);
        CELL_OFFSET_GRADE.put(60F, 500F);

        //配置错误级别的描述
        ERROR_LEVEL_DESCRIBE.put(0, "wcs.reportForm.errorLevelDescribe.0");
        ERROR_LEVEL_DESCRIBE.put(1, "wcs.reportForm.errorLevelDescribe.1");
        ERROR_LEVEL_DESCRIBE.put(2, "wcs.reportForm.errorLevelDescribe.2");
        ERROR_LEVEL_DESCRIBE.put(3, "wcs.reportForm.errorLevelDescribe.3");
        ERROR_LEVEL_DESCRIBE.put(4, "wcs.reportForm.errorLevelDescribe.4");
        ERROR_LEVEL_DESCRIBE.put(5, "wcs.reportForm.errorLevelDescribe.5");
    }

}
