package com.dao.dto.simulator.general.factsheet;

import lombok.Data;

/**
 * Maximum lengths of strings
 *
 * @author wallen
 * @date 2022/11/23 09:47
 */
@Data
public class GeneralMaxStringLen {
    /**
     * Maximum MQTT message length
     */
    private Integer msgLen;
    /**
     * Maximum length of serial-number part in MQTT-topics.
     * Affected parameters:
     * order.vehicleCode
     * instantActions.vehicleCode
     * state.SerialNumber
     * visualization.vehicleCode
     * connection.vehicleCode
     */
    private Integer topicSerialLen;
    /**
     * Maximum length of all other parts in MQTT topics.
     * Affected parameters:
     * order.timestamp
     * order.version
     * order.manufacturer
     * instantActions.timestamp
     * instantActions.version
     * instantActions.manufacturer
     * state.timestamp
     * state.version
     * state.manufacturer
     * visualization.timestamp
     * visualization.version
     * visualization.manufacturer
     * connection.timestamp
     * connection.version
     * connection.manufacturer
     */
    private Integer topicElemLen;
    /**
     * Maximum length of ID-Strings.
     *
     * Affected parameters:
     * order.orderId
     * order.zoneSetId
     * node.nodeId
     * nodePosition.mapId
     * action.actionId
     * edge.edgeId
     * edge.startNodeId
     * edge.endNodeId
     */
    private Integer idLen;
    /**
     * If "true" ID-strings need to contain numerical values only.(是否id仅含数字)
     */
    private Boolean idNumericalOnly;
    /**
     * Maximum length of ENUM- and Key-Strings
     * Affected parameters:
     * action.actionType action.blockingType
     * edge.direction
     * actionParameter.key
     * state.operatingMode
     * load.loadPosition
     * load.loadType
     * actionState.actionStatus
     * error.errorType
     * error.errorLevel
     * errorReference.referenceKey
     * info.infoType
     * info.infoLevel
     * safetyState.eStop
     * connection.connectionState
     */
    private Integer enumLen;
    /**
     * Maximum length of loadId Strings
     */
    private Integer loadIdLen;
}
