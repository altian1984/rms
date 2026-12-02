package com.dao.mapf;

import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.Line;
import com.dao.mapf.pojo.map.Point;

import java.util.List;

public class MapfMain {

	/**
	 *      1(0,0)  -2.0->   2(2,0)
	 *        |                |
	 *       1.0              2.2
	 *        V                V
	 *      3(0,-4)  -3.0->   4(2,-4)
	 * @param args
	 */
	public static void main(String[] args) {
		GraphMap graphMap = new GraphMap();
		graphMap.addLine(new Point("1",0,0),new Point("2",2,0),2.0);
		graphMap.addLine(new Point("1",0,0),new Point("3",0,-4),1.0);
		graphMap.addLine(new Point("2",2,0),new Point("4",2,-4),2.2);
		graphMap.addLine(new Point("3",0,-4),new Point("4",2,-4),3.0);

		List<Line> path= new AStarShortestPath(graphMap,270,null, null, 0,null,null,null, null).getPath("1","4",null);
		if(path!=null) {
			for (Line p : path) {
				System.out.print(p.getId() + " -> ");
			}
		}else{
			System.out.print(" 路径为原点 ");
		}
		//TODO  写到 Test case 中
	}
}
