package com.dao.util;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public class NullSafeConcurrentMap<K, V> implements Map<K, V> {

	// 伪装 null 的占位符
	private static final Object NULL_VALUE = new Object();

	private final ConcurrentMap<K, Object> map = new ConcurrentHashMap<>();

	@Override
	public V get(Object key) {
		Object value = map.get(key);
		return value == NULL_VALUE ? null : (V) value;
	}

	@Override
	public V put(K key, V value) {
		Object prev = map.put(key, value == null ? NULL_VALUE : value);
		return prev == NULL_VALUE ? null : (V) prev;
	}

	@Override
	public V remove(Object key) {
		Object prev = map.remove(key);
		return prev == NULL_VALUE ? null : (V) prev;
	}

	@Override
	public void putAll(Map<? extends K, ? extends V> m) {
		for (Entry<? extends K, ? extends V> e : m.entrySet()) {
			put(e.getKey(), e.getValue());
		}
	}

	@Override
	public void clear() {
		map.clear();
	}

	@Override
	public Set<K> keySet() {
		return map.keySet();
	}

	@Override
	public Collection<V> values() {
		List<V> result = new ArrayList<>(map.size());
		for (Object v : map.values()) {
			result.add(v == NULL_VALUE ? null : (V) v);
		}
		return result;
	}

	@Override
	public Set<Entry<K, V>> entrySet() {
		Set<Entry<K, V>> result = new HashSet<>();
		for (Entry<K, Object> entry : map.entrySet()) {
			K key = entry.getKey();
			Object val = entry.getValue();
			V value = val == NULL_VALUE ? null : (V) val;
			result.add(new AbstractMap.SimpleEntry<>(key, value));
		}
		return result;
	}

	@Override
	public int size() {
		return map.size();
	}

	@Override
	public boolean isEmpty() {
		return map.isEmpty();
	}

	@Override
	public boolean containsKey(Object key) {
		return map.containsKey(key);
	}

	@Override
	public boolean containsValue(Object value) {
		Object target = (value == null) ? NULL_VALUE : value;
		return map.containsValue(target);
	}

	@Override
	public String toString() {
		return entrySet().toString();
	}
}

