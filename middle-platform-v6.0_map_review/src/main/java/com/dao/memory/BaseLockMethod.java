package com.dao.memory;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/09/02
 */
public class BaseLockMethod {

    public <T> T getLockValueByKey(Map<String, T> locks, String key) {
        T result = locks.get(key);
        return result;
    }

    public <T> T getLockValueByKey(Map<Integer, T> locks, Integer key) {
        T result = locks.get(key);
        return result;
    }

    public <T> T lock(Map<String, T> locks, String key, T value) {
        T result = locks.putIfAbsent(key, value);
        return result;
    }

    public <T> T lock(Map<Integer, T> locks, Integer key, T value) {
        T result = locks.putIfAbsent(key, value);
        return result;
    }

    public <T> T updateLockValue(Map<String, T> locks, String key, T newValue) {
        T result = locks.put(key, newValue);
        return result;
    }

    public <T> T updateLockValue(Map<Integer, T> locks, Integer key, T newValue) {
        T result = locks.put(key, newValue);
        return result;
    }

    public <T> T unlock(Map<String, T> locks, String key) {
        T result = locks.remove(key);
        return result;
    }

    public <T> T unlock(Map<Integer, T> locks, Integer key) {
        T result = locks.remove(key);
        return result;
    }

    public <T> Boolean unlock(Map<String, T> locks, String key, Object value) {
        Boolean result = locks.remove(key, value);
        return result;
    }

    /**
     * 添加查询索引
     *
     * @param map
     * @param index
     * @return
     */
    public void addIndex(Map<String, String> map, String index) {
        map.put(index, index);
    }

    /**
     * 添加查询索引
     *
     * @param map
     * @param index
     * @return
     */
    public void addIndex(Map<Integer, Integer> map, Integer index) {
        map.put(index, index);
    }

    /**
     * 删除索引
     *
     * @param map
     * @param index
     * @return
     */
    public void removeIndex(Map<String, String> map, String index) {
        map.remove(index);
    }

    /**
     * 添加索引
     * @param indexMap
     * @param key
     * @param cellId
     */
    public void addOneToManyIndex(Map<String, Set<Integer>> indexMap, String key, Integer cellId) {
        if (indexMap != null) {
            Set<Integer> integerList = indexMap.get(key);
            if (integerList == null) {
                integerList = new CopyOnWriteArraySet<>();
            }
            //不存在，就添加
            integerList.add(cellId);
            indexMap.put(key, integerList);
        }
    }

    public void addOneToManyIndex(Map<Integer, List<Integer>> indexMap, Integer key, Integer cellId) {
        if (indexMap != null) {
            List<Integer> integerList = indexMap.get(key);
            if (integerList == null) {
                integerList = new CopyOnWriteArrayList<>();
            }
            //不存在，就添加
            if (integerList.indexOf(cellId) < 0) {
                integerList.add(cellId);
            }
            indexMap.put(key, integerList);
        }
    }

//    public void removeOneToManyIndex(Map<String, List<Integer>> indexMap, String key, Integer locationId) {
//        if (indexMap != null) {
//            List<Integer> integerList = indexMap.get(key);
//            if (integerList == null) {
//                indexMap.remove(key);
//                return;
//            }
//            integerList.remove(locationId);
//            if (integerList.size() == 0) {
//                indexMap.remove(key);
//            } else {
//                indexMap.put(key, integerList);
//            }
//
//        }
//    }

    public void removeOneToManyIndex(Map<String, Set<Integer>> indexMap, String key, Integer cellId) {
        if (indexMap != null) {
            Set<Integer> integerList = indexMap.get(key);
            if (integerList == null) {
                indexMap.remove(key);
                return;
            }
            integerList.remove(cellId);
            if (integerList.size() == 0) {
                indexMap.remove(key);
            } else {
                indexMap.put(key, integerList);
            }

        }
    }

}
