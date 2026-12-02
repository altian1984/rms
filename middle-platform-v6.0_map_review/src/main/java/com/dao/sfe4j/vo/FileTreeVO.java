package com.dao.sfe4j.vo;

import java.util.Set;

public class FileTreeVO {
    private FileVO currentDirectory;
    private String[] shortDirs; //文件夹名字s
    private String[] fullDirs; // 路径名字s
    private FileVO parentDirectory;
    private Set<FileVO> childDirectories;
    private Set<FileVO> files;

    public FileVO getCurrentDirectory() {
        return currentDirectory;
    }

    public String[] getShortDirs() {
        return shortDirs;
    }

    public String[] getFullDirs() {
        return fullDirs;
    }

//     <#assign currentDirectoryFullName = fileTree.currentDirectory.fullName >
//    <ol class="breadcrumb">
//    $
//            <#if currentDirectoryFullName == '/'>
//            /
//        <#else>
//            <#list currentDirectoryFullName?split("/") as x>
//                <#if x!=''>
//                    <#assign currentFullFolder = currentDirectoryFullName?substring(0, currentDirectoryFullName?index_of(x)) + x>
//                    <#if currentDirectoryFullName?index_of(x) != 0>/</#if>
//                    <a href="?dir=${currentFullFolder}&siteId=${siteId}&token=${token}"
//    data-toggle="tooltip" data-placement="top" title="View '${currentFullFolder}' Folder">${x}</a>
//                </#if>
//            </#list>
//        </#if>
//    </ol>

    public void setCurrentDirectory(FileVO currentDirectory) {
        this.currentDirectory = currentDirectory;

        if(currentDirectory!=null && currentDirectory.getFullName()!=null){
            shortDirs = currentDirectory.getFullName().split("/");
            fullDirs = new String[shortDirs.length];
            for(int i=0;i<shortDirs.length;i++){
                if(i>0) {
                    if(i>1){// c:\aa\bb  /aa/bb
                        fullDirs[i] = fullDirs[i - 1] + "/" + shortDirs[i];
                    }else{ // c:\aa  /aa
                        fullDirs[i] = fullDirs[i - 1]+ shortDirs[i];
                    }
                }else{//i==0 如c:\   /   这种根目录
                    fullDirs[i] = shortDirs[i] + "/" ;
                }
            }
        }

    }



    public FileVO getParentDirectory() {
        return parentDirectory;
    }

    public void setParentDirectory(FileVO parentDirectory) {
        this.parentDirectory = parentDirectory;
    }

    public Set<FileVO> getChildDirectories() {
        return childDirectories;
    }

    public void setChildDirectories(Set<FileVO> childDirectories) {
        this.childDirectories = childDirectories;
    }

    public Set<FileVO> getFiles() {
        return files;
    }

    public void setFiles(Set<FileVO> files) {
        this.files = files;
    }
}
