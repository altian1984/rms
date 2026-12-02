package com.dao.certificate.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import oshi.hardware.HWDiskStore;
import oshi.hardware.HWPartition;

import java.util.ArrayList;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ServerHardwareDTO {

    private long availableMemory;
    private long totalMemory;
    private long swapUsedMemory;
    private long swapTotalMemory;
    private long totalCpu;
    private long useCpu;
    private long niceCpu;
    private long sysCpu;
    private long idleCpu;
    private long ioWaitCpu;
    private long irqCpu;
    private long softirqCpu;
    private long stealCpu;

    private List<Disk> disks;

    public void setDisks(HWDiskStore[] hwDiskStores){
        if(hwDiskStores != null){
            List<Disk> d = new ArrayList<>();
            for (HWDiskStore disk : hwDiskStores) {
                Disk diskStore = new Disk();
                diskStore.setName(disk.getName());
                diskStore.setModel(disk.getModel());
                diskStore.setSerial(disk.getSerial());
                diskStore.setSize(disk.getSize());
                diskStore.setReads(disk.getReads());
                diskStore.setReadBytes(disk.getReadBytes());
                diskStore.setWrites(disk.getWrites());
                diskStore.setWriteBytes(disk.getWriteBytes());
                diskStore.setTransferTime(disk.getTransferTime());

                HWPartition[] partitions = disk.getPartitions();
                if (partitions == null) {
                    // TODO Remove when all OS's implemented
                    continue;
                }
                List<Partition> ps = new ArrayList<>();
                for (HWPartition part : partitions) {
                    Partition partition = new Partition();
                    partition.setIdentification(part.getIdentification());
                    partition.setName(part.getName());
                    partition.setType(part.getType());
                    partition.setMountPoint(part.getMountPoint());
                    partition.setMajor(part.getMajor());
                    partition.setMinor(part.getMinor());
                    partition.setSize(part.getSize());
                    ps.add(partition);
                }
                diskStore.setPartitionList(ps);
                d.add(diskStore);
            }
            this.disks = d;
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class Disk{
        String name;
        String model;
        String serial;
        long size;
        long reads;
        long readBytes;
        long writes;
        long writeBytes;
        long transferTime;
        List<Partition> partitionList;
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    static class Partition{
        String identification;
        String name;
        String type;
        int major;
        int minor;
        long size;
        String mountPoint;
    }
}
