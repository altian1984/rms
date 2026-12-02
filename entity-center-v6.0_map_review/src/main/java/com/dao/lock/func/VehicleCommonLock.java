package com.dao.lock.func;

import com.dao.dto.base.vda5050.NodePosition;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.dto.base.vda5050.VehicleAction;
import com.dao.entity.action.ActionType;
import com.dao.entity.geometry.BoxType;
import com.dao.entity.geometry.Position;
import com.dao.entity.lock.LockCell;
import com.dao.entity.lock.LockLevel;
import com.dao.entity.model.VehicleModel;
import com.dao.util.JsonUtils;
import org.springframework.util.CollectionUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * 通用路径/锁格方法
 */

public class VehicleCommonLock {


    /**
     * 获取旋转的锁
     * @param actionId
     * @param vehicleModel
     * @param node
     * @return
     */
    public static Map<LockLevel, LockCell> getTurnLockCell(String actionId, VehicleModel vehicleModel, OrderNode node){

        NodePosition nodePosition = node.getNodePosition();
        Position position = new Position();
        position.setX(nodePosition.getX().intValue());
        position.setY(nodePosition.getY().intValue());
        Map<LockLevel, LockCell> lockCellMap = new HashMap<>();
        Map<LockLevel, LockCell> targetLocks = node.getOtherLevelTargetLock();
        LockCell lockCell = new LockCell(vehicleModel.getGeoModel().getDimension(), position,node.getTargetAngle());
        lockCell.setVehicleUniqueId(node.getVehicleUniqueId());
        lockCell.setBoxType(BoxType.Circle);
        lockCell.setNodeId(node.getNodePosition().getNaviId());
        lockCell.setLocationId(node.getNodePosition().getLocationId());
        lockCell.setNavId(node.getNodeId());
        lockCell.setLockLevel(LockLevel.BODY);
        lockCellMap.put(LockLevel.BODY,lockCell);

        LockCell arriveCell = new LockCell(vehicleModel.getGeoModel().getDimension(), position,node.getTargetAngle());
        arriveCell.setVehicleUniqueId(node.getVehicleUniqueId());
        arriveCell.setBoxType(BoxType.Circle);
        arriveCell.setNodeId(node.getNodePosition().getNaviId());
        arriveCell.setNavId(node.getNodeId());
        arriveCell.setLocationId(node.getNodePosition().getLocationId());
        arriveCell.setLockLevel(LockLevel.BODY);
        node.addLockCell(arriveCell);
        if("B3".equals(actionId)){
            for(Map.Entry<LockLevel, LockCell> lockCellEntry:targetLocks.entrySet()){
                LockLevel lockLevel = lockCellEntry.getKey();
                LockCell lock = lockCellEntry.getValue();
                if(!lockLevel.equals(LockLevel.BODY)){
                    lock.getGeoModel().setAngle(node.getTargetAngle());
                    lock.setBoxType(BoxType.Circle);
                    lockCellMap.put(lockLevel,lock);
                    String clone = JsonUtils.getGson().toJson(lock);
                    LockCell arriveLock = JsonUtils.getGson().fromJson(clone, LockCell.class);
                    arriveLock.setBoxType(BoxType.Circle);
                    node.addLockCell(arriveLock);
                }
            }
        }
        return lockCellMap;
    }


    /**
     * 动作添加lockcell
     * @param action
     * @param orderNode
     */
    public static Map<LockLevel, LockCell> getActionLockCell(VehicleAction action, VehicleModel vehicleModel, OrderNode orderNode){
        Map<LockLevel, LockCell> needLockCell = null;
        if(ActionType.Turn.toString().equals(action.getActionType())){
            needLockCell = getTurnLockCell(action.getActionId(),vehicleModel,orderNode);
        }else{
            needLockCell = new HashMap<>();
            if(!CollectionUtils.isEmpty(orderNode.getOtherLevelTargetLock())){
                for(Map.Entry<LockLevel, LockCell> lockCellEntry : orderNode.getOtherLevelTargetLock().entrySet()){
                    LockLevel lockLevel = lockCellEntry.getKey();
                    if(!LockLevel.BODY.equals(lockLevel)){
                        needLockCell.put(lockLevel,lockCellEntry.getValue());
                    }
                }
            }
        }
        return needLockCell;
    }

}
