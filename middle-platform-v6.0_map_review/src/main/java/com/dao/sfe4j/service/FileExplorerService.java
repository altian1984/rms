package com.dao.sfe4j.service;

import com.dao.sfe4j.configuration.Sfe4jConfiguration;
import com.dao.sfe4j.constant.GlobalConstants;
import com.dao.sfe4j.util.FileUtils;
import com.dao.sfe4j.vo.FileContentVO;
import com.dao.sfe4j.vo.FileTreeVO;
import com.dao.sfe4j.vo.FileVO;
import org.apache.commons.lang3.StringUtils;

import java.io.*;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

public class FileExplorerService {

    private Sfe4jConfiguration sfe4jConfiguration;

    public Map<String, Object> buildMetaInfo() {
        Map<String, Object> metaInfo = new HashMap<>();
        metaInfo.put("title", StringUtils.isNotEmpty(sfe4jConfiguration.getTitle()) ? sfe4jConfiguration.getTitle() : GlobalConstants.DEFAULT_TITLE);
        metaInfo.put("description", StringUtils.isNotEmpty(sfe4jConfiguration.getDescription()) ? sfe4jConfiguration.getDescription() : GlobalConstants.DEFAULT_DESCRIPTION);
        metaInfo.put("quickLinks", sfe4jConfiguration.getQuickLinks() != null ? sfe4jConfiguration.getQuickLinks() : Collections.emptyMap());
        return metaInfo;
    }

    public FileTreeVO buildFileTree(String siteId, String dir) {
        String logPath = sfe4jConfiguration.getBaseDirPath();
        String baseSiteDir = logPath+File.separator+siteId;

        String currentDirectoryPath = null;
        if(StringUtils.equals(baseSiteDir, dir)){
            currentDirectoryPath = dir;
        }else{
            if(dir!=null && !dir.startsWith(logPath)){
                dir = baseSiteDir+File.separator+dir;
            }
            if(dir != null){
                currentDirectoryPath = dir;
            }else{
                //dir空则表示初始路径
                currentDirectoryPath = logPath;
            }
            //currentDirectoryPath = StringUtils.isNotEmpty(dir) ? dir : baseSiteDir;
        }

        //currentDirectoryPath = currentDirectoryPath.replace("\\","/");

        File currentDirectory = new File(currentDirectoryPath);

        if (sfe4jConfiguration.getRestrictToBaseDir() && !isWithinBase(currentDirectory)) {
            currentDirectory = new File(baseSiteDir);
        }

        Set<FileVO> childDirectories = new TreeSet<>();
        Set<FileVO> files = new TreeSet<>();

        try {
            File[] fileArray = currentDirectory.listFiles();
            if(!currentDirectory.exists()){
                if(!StringUtils.equals(baseSiteDir, dir)){
                    return  buildFileTree(siteId,baseSiteDir);
                }else {
                    return null;
                }
            }
            // 如果找不到目录，就还显示根目录
            if(fileArray == null){
                return null;
            }
            for (File file : fileArray) {
                if(file.getPath().contains("global") || file.getPath().endsWith(siteId) || file.getPath().contains(siteId+"/")){
                    if (file.isDirectory()) {
                        childDirectories.add(new FileVO(file));
                    } else {
                        FileVO fileVO = new FileVO(file);
                        boolean flag = files.add(fileVO);
                        System.out.println(flag);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            // 如果找不到目录，就还显示根目录
            if(!StringUtils.equals(baseSiteDir, dir)){
                return  buildFileTree(siteId, baseSiteDir);
            }else {
                return null;
            }

        }

        FileTreeVO fileTree = new FileTreeVO();
        fileTree.setCurrentDirectory(new FileVO(currentDirectory));
        if (currentDirectory.getParentFile() != null
                && (!sfe4jConfiguration.getRestrictToBaseDir() || isWithinBase(currentDirectory.getParentFile()))) {
            fileTree.setParentDirectory(new FileVO(currentDirectory.getParentFile()));
        }
        fileTree.setChildDirectories(childDirectories);
        fileTree.setFiles(files);

        return fileTree;
    }

    private boolean isWithinBase(File dir) {
        boolean isWithinBase = false;
        File localDir = dir;
        File baseDir = new File(sfe4jConfiguration.getBaseDirPath());
        if (baseDir.equals(dir)) {
            isWithinBase = true;
        }

        while (!isWithinBase && localDir.getParentFile() != null) {
            if (baseDir.equals(localDir.getParentFile())) {
                isWithinBase = true;
            }
            localDir = localDir.getParentFile();
        }

        return isWithinBase;
    }

    /**
     * Setter
     */
    public void setSfe4jConfiguration(Sfe4jConfiguration sfe4jConfiguration) {
        this.sfe4jConfiguration = sfe4jConfiguration;
    }

    public String readSmallFile(String filePath) {
            File file = new File(filePath);
            //文件小于100K才能读
            if(file.exists() && file.length()<1024*100){
                try {
                    return new String(FileUtils.readToByteArray(file));
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }

        return "Sorry, file size is bigger than 100KB, please go back and download to view.";
    }

    public FileContentVO readFile(String filePath) {
        try {
            File file = new File(filePath);

            FileContentVO fileContentVO = new FileContentVO();

            fileContentVO.setFileName(file.getName());

            //文件大约100K，且文件名不是zip，则压缩
            if(file.length()>1024*100 && !".zip".endsWith(file.getName())&& !".gz".endsWith(file.getName())){
                fileContentVO.setContent(zipFile(file));
                fileContentVO.setFileName(file.getName()+".zip");
            }else{
                fileContentVO.setContent(FileUtils.readToByteArray(file));
            }

            return fileContentVO;
        } catch (IOException exp) {
            return null;
        }
    }

    //设置zip响应格式
    private byte[] zipFile(File file) throws IOException {

            ZipOutputStream zipOut = null;

        InputStream is = null;
        ByteArrayOutputStream buffer;
        try {
            is = new FileInputStream(file);

            buffer = new ByteArrayOutputStream();

            zipOut = new ZipOutputStream(buffer);
            ZipEntry zipEntry = new ZipEntry(file.getName());
            zipOut.putNextEntry(zipEntry);

            int nRead;
            byte[] data = new byte[1024];
            while ((nRead = is.read(data, 0, data.length)) != -1) {
                zipOut.write(data, 0, nRead);
            }

            zipOut.flush();
        } finally {
            zipOut.closeEntry();
            is.close();
            zipOut.close();

        }





            return buffer.toByteArray();
    }


}
