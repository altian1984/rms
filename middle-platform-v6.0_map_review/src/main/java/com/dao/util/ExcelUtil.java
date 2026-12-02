package com.dao.util;

import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.metadata.BaseRowModel;
import com.alibaba.excel.metadata.Sheet;
import com.alibaba.excel.metadata.Table;
import com.alibaba.excel.support.ExcelTypeEnum;
import com.dao.common.EasyExcelParam;
import com.dao.common.ResultCode;
import com.dao.common.exception.RMSException;
import org.apache.poi.hssf.usermodel.HSSFRow;
import org.apache.poi.hssf.usermodel.HSSFSheet;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.springframework.util.CollectionUtils;

import javax.servlet.http.HttpServletResponse;
import java.io.*;
import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * @author zhuyc
 * @description: easyExcel工具类
 * @date 2019-08-21 11:41
 */
public class ExcelUtil {

    /**
     * 根据参数导出excel文件
     *
     * @param response   响应
     * @param excelParam easyExcel参数实体
     * @param typeEnum   excel类型（后缀名）
     */
    public static void exportExcel(HttpServletResponse response, EasyExcelParam excelParam, ExcelTypeEnum typeEnum, List<List<String>> head) {
        //检查必填参数是否为空
        if (!excelParam.isValid()) {
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.excel.mustParamIsEmpty");
        }

        OutputStream toClient = null;
        ZipOutputStream zipOut = null;
        try {
            //设置zip响应格式
            response.setHeader("content-type", "application/octet-stream");
            response.setContentType("application/octet-stream");

            // 下载文件能正常显示中文
            response.setHeader("Content-Disposition", "attachment;filename=" + URLEncoder.encode(excelParam.getExcelName() + ".zip", "UTF-8"));
            response.addHeader("fileName", URLEncoder.encode(excelParam.getExcelName() + ".zip", "UTF-8"));

            toClient = new BufferedOutputStream(response.getOutputStream());
            zipOut = new ZipOutputStream(toClient);
            ZipEntry zipEntry = new ZipEntry(excelParam.getExcelName() + typeEnum.getValue());
            zipOut.putNextEntry(zipEntry);
            ExcelWriter writer = new ExcelWriter(zipOut, typeEnum);

            //循环遍历生成sheet页
            int i = 1;
            for (Map.Entry<String, List<? extends BaseRowModel>> entry : excelParam.getData().entrySet()) {
                Sheet sheet = new Sheet(i, 0, excelParam.getDataModelClazz());
                sheet.setSheetName(entry.getKey());
                if(head != null || !CollectionUtils.isEmpty(head)){
                    Table table = new Table(i);
                    table.setHead(head);
                    table.setClazz(excelParam.getDataModelClazz());
                    writer.write(entry.getValue(), sheet, table);
                }else{
                    writer.write(entry.getValue(), sheet);
                }
                i++;
            }

            writer.finish();
            zipOut.flush();
            toClient.flush();
        } catch (IOException e) {
            e.printStackTrace();
            throw new RMSException(ResultCode.FAILED.getCode(), "wcs.wcsException.excel.exportFail" + e.getMessage());
        } finally {
            try {
                if (null != zipOut) {
                    zipOut.close();
                }

                if (null != toClient) {
                    toClient.close();
                }
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }

    public static void main(String[] args) throws Exception{
        List<String> title = new ArrayList<>();
        title.add("名字");
        title.add("年龄");
        List<String> zdlist = new ArrayList<>();
        zdlist.add("1");
        zdlist.add("2");
        List<Map<String,Object>> datalist = new ArrayList<>();
        Map<String,Object> objectMap = new HashMap<>();
        objectMap.put("1","wrf");
        objectMap.put("2","20");
        datalist.add(objectMap);

        Map<String,Object> objectMap1 = new HashMap<>();
        objectMap1.put("1","www");
        objectMap1.put("2","21");
        datalist.add(objectMap1);
        createExcel("/Users/wangrifeng/Downloads/","test.xlsm",title,zdlist,datalist);
    }

    public static boolean createExcel(String filepath, String filename, List<String> titlelist, List<String> zdlist, List<Map<String,Object>> datalist) throws IOException {
        boolean success = false;
        try {
            //创建HSSFWorkbook对象(excel的文档对象)
            HSSFWorkbook wb = new HSSFWorkbook();
            // 建立新的sheet对象（excel的表单）
            HSSFSheet sheet = wb.createSheet("sheet1");
            // 在sheet里创建第一行，参数为行索引(excel的行)，可以是0～65535之间的任何一个
            HSSFRow row0 = sheet.createRow(0);
            // 添加表头
            for(int i = 0;i<titlelist.size();i++){
                row0.createCell(i).setCellValue(titlelist.get(i));
            }
            //添加表中内容
            for(int row = 0;row<datalist.size();row++){//数据行
                //创建新行
                HSSFRow newrow = sheet.createRow(row+1);//数据从第二行开始
                //获取该行的数据
                @SuppressWarnings("unchecked")
                Map<String,Object> data = datalist.get(row);

                for(int col = 0;col<zdlist.size();col++){//列
                    //数据从第一列开始
                    //创建单元格并放入数据
                    newrow.createCell(col).setCellValue(data!=null&&data.get(zdlist.get(col))!=null?String.valueOf(data.get(zdlist.get(col))):"");
                }
            }

            //isChartPathExist(filepath+filename);

            //输出Excel文件1
            FileOutputStream output=new FileOutputStream(filepath+filename);
            wb.write(output);//写入磁盘
            output.close();
            success = true;
        } catch (Exception e) {
            success = false;
            e.printStackTrace();
        }
        return success;
    }


    /**
     * 判断文件夹是否存在，如果不存在则新建
     *
     * @param dirPath 文件夹路径
     */
    public static void isChartPathExist(String dirPath) {
        File file = new File(dirPath);
        if (!file.exists()) {
            file.mkdirs();
        }
    }

}
