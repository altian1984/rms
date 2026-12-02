package com.dao.classloader;

public class TestEncrypt implements TestEncryptInterface {
	@Override
	public void test() {
		System.out.println("testBefore2 succeed ==+++++++++++++++++++++++");

//调用算法的时候要看下 是否启动了线程
		//这里面要启动一个线程，如果是USB模式，每4小时看下usb是否还在，如果不在，开始警告，连续N次（这个配在license里，默认72 三天）。就拒绝服务
	}
}
