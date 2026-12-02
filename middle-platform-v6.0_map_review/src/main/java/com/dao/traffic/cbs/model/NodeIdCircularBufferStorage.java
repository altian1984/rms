package com.dao.traffic.cbs.model;

import com.dao.util.NullSafeConcurrentMap;
import lombok.Data;

import java.util.Collection;
import java.util.Set;

/**
 * @author Jie.Tan
 * @date 2025/5/27 15:11
 */
@Data
public class NodeIdCircularBufferStorage {

    private int bufferCapacity;

    // 点位和点位NodeIdCircularBuffer的映射
    private final NullSafeConcurrentMap<String, NodeIdCircularBuffer> vehicleBuffers = new NullSafeConcurrentMap<>();

    public NodeIdCircularBufferStorage(int bufferCapacity) {
        this.bufferCapacity = bufferCapacity;
    }

    public void updateBufferCapacity(int bufferCapacity) {
        if (this.bufferCapacity == bufferCapacity) {
            return;
        }
        this.bufferCapacity = bufferCapacity;
        this.vehicleBuffers.clear();
    }

    public void add(String nodeId, boolean isUse) {
        NodeIdCircularBuffer buffer = vehicleBuffers.computeIfAbsent(nodeId, k -> new NodeIdCircularBuffer(bufferCapacity));
        buffer.add(isUse);
    }

    public void addUsedNodeIds(Collection<String> nodeIds) {

        // 对 vehicleBuffers 进行遍历，如果 nodeIds 中包含了 vehicleBuffers 的 key，则调用 add 方法
        for (String nodeId : vehicleBuffers.keySet()) {
            add(nodeId, nodeIds.contains(nodeId));
        }

        // 对 nodeIds 进行遍历，如果 vehicleBuffers 中不包含该 key，则调用 add 方法
        for (String nodeId : nodeIds) {
            if (!vehicleBuffers.containsKey(nodeId)) {
                add(nodeId, true);
            }
        }
    }

    public int queryNodeUseCount(String nodeId) {
        NodeIdCircularBuffer buffer = vehicleBuffers.get(nodeId);
        if (buffer == null) {
            return 0;
        }
        return buffer.queryUsedCount();
    }

    public Set<String> getUsedNodeIds() {
        return vehicleBuffers.keySet();
    }

    private void removeEmptyBuffers() {
        // 如果 NodeIdCircularBuffer.isAllFalse() 为 true，则从 vehicleBuffers 中移除该 key
        vehicleBuffers.entrySet().removeIf(entry -> entry.getValue().isAllFalse());
    }
}
