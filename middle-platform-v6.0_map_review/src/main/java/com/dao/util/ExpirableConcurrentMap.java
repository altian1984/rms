package com.dao.util;

import java.util.Map;
import com.dao.util.NullSafeConcurrentMap;

/**
 * ExpirableNullSafeConcurrentMap 实现带过期时间的缓存
 * @author Wesley
 */
public class ExpirableConcurrentMap<K,V>{

	/**
	 * 预缓存信息
	 */
	private  final Map<K,V> cacheMap = new NullSafeConcurrentMap<>();

	private  final Map<K,Long> cacheTimeMap = new NullSafeConcurrentMap<>();

//	/**
//	 * 每个缓存生效时间2小时
//	 */
//	public  final static long CACHE_HOLD_TIME_2H = 2 * 60 * 60 * 1000L;
//
//	/**
//	 * 每个缓存生效时间12小时
//	 */
//	public  final long CACHE_HOLD_TIME_12H = 12 * 60 * 60 * 1000L;
//
//	/**
//	 * 每个缓存生效时间24小时
//	 */
//	public  final long CACHE_HOLD_TIME_24H = 24 * 60 * 60 * 1000L;


	/**
	 * 存放一个缓存对象，保存时间为holdTime
	 *
	 * @param cacheName
	 * @param obj
	 * @param holdTime
	 */
	public  void put(K cacheName, V obj, long holdTime) {
		if (checkCacheName(cacheName)) {
			return;
		}
		this.cacheMap.put(cacheName, obj);
		this.cacheTimeMap.put(cacheName, System.currentTimeMillis() + holdTime);
	}

	/**
	 * 取出一个缓存对象
	 *
	 * @param cacheName
	 * @return
	 */
	public  V get(K cacheName) {
		if (checkCacheName(cacheName)) {
			return this.cacheMap.get(cacheName);
		}
		return null;
	}

	/**
	 * 删除所有缓存
	 */
	public  void removeAll() {
		cacheMap.clear();
		cacheTimeMap.clear();
	}

	/**
	 * 删除某个缓存
	 *
	 * @param cacheName
	 */
	public  void remove(K cacheName) {
		cacheMap.remove(cacheName);
		cacheTimeMap.remove(cacheName);
	}

	/**
	 * 检查缓存对象是否存在，
	 * 若不存在，则返回false
	 * 若存在，检查其是否已过有效期，如果已经过了则删除该缓存并返回false
	 *
	 * @param cacheName
	 * @return
	 */
	public  boolean checkCacheName(K cacheName) {
		Long cacheHoldTime = cacheTimeMap.get(cacheName);
		if (cacheHoldTime == null || cacheHoldTime == 0L) {
			return false;
		}
		if (cacheHoldTime < System.currentTimeMillis()) {
			remove(cacheName);
			return false;
		}
		return true;
	}

}