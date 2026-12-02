package com.dao.vehicle.adapter.example;

import com.dao.dto.task.vda5050.VehicleOrder;
import com.dao.entity.vehicle.Vehicle;

/**
 * 适配器调用例子
 * @author Jie.Tan
 * @date 2022/4/15 5:03 PM
 */
public class AdapterUseExample {

    public static void main(String[] args) {

        VehicleOrder vehicleOrder = new VehicleOrder();

        // 根据小车选到确定的任务处理方法
        Vehicle vehicle = new Vehicle();
        String vehicleType = vehicle.getVehicleType(); // vehicleType里面要定义好用什么适配器

        if (vehicleType.equals("latent-mu")) { // 牧星潜伏车
            // LatentMuAdapterTaskHandler handler = new LatentMuAdapterTaskHandler();

        }
        else if (vehicleType.equals("sorter-mu")){ // 牧星分拣车
            // SorterMuAdapterTaskHandler handler = new SorterMuAdapterTaskHandler();
        }
    }

}
