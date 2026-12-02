package com.dao.util;

import org.apache.commons.lang3.StringUtils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

/**
 * @author jiewang
 * @description
 * @date 2023/6/2
 */
public class CommandUtil {

    public static String run(String command) throws IOException {
        Scanner input = null;
        String result = "";
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(command);
            // 等待命令执行完成
            process.waitFor(10, TimeUnit.SECONDS);
            InputStream is = process.getInputStream();
            input = new Scanner(is);
            while (input.hasNextLine()) {
                result += input.nextLine() + "\n";
            }
            result = command + "\n" + result;
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            if (null != input) {
                input.close();
            }
            if (null != process) {
                process.destroy();
            }
        }
        return result;
    }

    public static String run(String[] command) throws IOException {
        Scanner input = null;
        String result = "";
        Process process = null;
        try {
            process = Runtime.getRuntime().exec(command);
            // 等待命令执行完成
            process.waitFor(10, TimeUnit.SECONDS);
            InputStream is = process.getInputStream();
            input = new Scanner(is);
            while (input.hasNextLine()) {
                result += input.nextLine() + "\n";
            }
            result = command + "\n" + result;
        } catch (InterruptedException e) {
            e.printStackTrace();
        } finally {
            if (null != input) {
                input.close();
            }
            if (null != process) {
                process.destroy();
            }
        }
        return result;
    }

    public static String getAllDevices() {
        //linux命令
        String command = "lsusb";
        //mac命令
        //String command = "system_profiler SPUSBDataType";
        String result = "";
        try {
            result = run(command);
        } catch (IOException e) {
            e.printStackTrace();
        }
        return result;
    }

    public static boolean checkDevice(String device) {
        if (StringUtils.isEmpty(device)) {
            return false;
        }
        String allDevices = getAllDevices();
        return allDevices.contains(device);
    }

    public static void main(String[] args) throws IOException {
//        String ll = run("lsusb");
        String ll = getAllDevices();
        //System.out.println(ll);
        System.out.println(ll.contains("096e:0304"));
    }
}
