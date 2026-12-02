package com.dao.util;

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;

public class InterfaceUtil {

    private static final String pluginPath = "/Users/wangrifeng/mushiny/code/backEnd/mushiny-latent-agv-adapter/target";

    public static Class<?> getInterfaceClass(String adapter){
        String path = pluginPath+"/"+adapter+".jar";
        try {
            File file = new File(path);
            URLClassLoader urlClassLoader = new URLClassLoader(new URL[]{file.toURI().toURL()},Thread.currentThread().getContextClassLoader());
            System.out.println(urlClassLoader);
        } catch (MalformedURLException e) {
            e.printStackTrace();
        }
        return null;
    }
}
