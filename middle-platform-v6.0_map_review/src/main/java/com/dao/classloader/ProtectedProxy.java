package com.dao.classloader;

import com.dao.dto.msg.VehicleNoChangeDTO;
import org.springframework.stereotype.Component;

/**
 *  保护类的工具
 */
@Component
public class ProtectedProxy {
	/*
	先在pom中 将类加到保护的class中，再在这边加入反射调用，coreClassName名字需用_ORI#结尾
	 */
	private String coreClassName = "org.jgrapht.alg.shortestpath.AStarGraphBuilder_ORI#";
	private String commonUtilClassName = "com.dao.util.CommonUtil_ORI#";

//	public String getMachineCode() throws Exception {
//		return (String) CoreLoader.getInstance().executeMethod(coreClassName, "getMachineCode");
//	}
//
//	public boolean checkLicense(boolean startCheck) {
//		return (boolean)CoreLoader.getInstance().executeMethod(coreClassName, "checkLicense",startCheck);
//	}



//	public AStarShortestPath<DefaultWeightedEdge> getEmptyShortestPath(MatrixMap map, String scopeCode, List<Cell> blockCells, List<PathNewCost> pathNewCosts, VehicleNoChangeDTO vehicleNoChangeDTO,
//																	   List<GraphEdgeDTO> graphEdgeDTOS,
//																	   int emptyHighwayCoefficient, int turnCoefficient, Map<Integer, Integer> vehiclesStopCellCosts, int vehicleDirection) {
//		return (AStarShortestPath<DefaultWeightedEdge>) CoreLoader.getInstance().executeMethod(coreClassName, "getEmptyShortestPath",
//				map,  scopeCode, blockCells,  pathNewCosts, vehicleNoChangeDTO,
//				graphEdgeDTOS,
//		 emptyHighwayCoefficient,  turnCoefficient, vehiclesStopCellCosts,  vehicleDirection);
//	}

	public String getLicenseFromCode(String code) {
		return (String) CoreLoader.getInstance().executeMethod(commonUtilClassName, "getLicenseFromCode",
				code);
	}

	public String getDateFromCode(String code) {
		return (String) CoreLoader.getInstance().executeMethod(commonUtilClassName, "getDateFromCode",
				code);
	}


	public static void main(String[] args) {
//		new CellTest();//TODO 找个地方初始调用下，保证加载
//		new ProtectedProxy().getEmptyShortestPath(null,null,null,null,null,null,
//				0,0,null,
//				0);

	}
}