package com.dao.util;

/**
 * @author Jie.Tan
 * @date 2023/6/16 8:38 PM
 */
public class RTUMessage {

    public static byte[] readDataMessage(int slaveAddress, int registerAddress, int count) {
        byte[] res = new byte[8];

        res[0] = (byte) (slaveAddress & 0xff);
        res[1] = (byte) 0x03;

        res[2] = (byte) (registerAddress >> 8 & 0xff);
        res[3] = (byte) (registerAddress & 0xff);

        res[4] = (byte) (count >> 8 & 0xff);
        res[5] = (byte) (count & 0xff);

        int crc16 = CRC16.calcCrc16(res, 0, res.length - 2);
        res[6] = (byte) (crc16 & 0xff);
        res[7] = (byte) (crc16 >> 8 & 0xff);

        return res;
    }

    public static byte[] writeDataMessage(int slaveAddress, int registerAddress, int count, int[] data) {
        int len = 7 + 2 * count;
        byte[] res = new byte[len];

        res[0] = (byte) ((byte) slaveAddress & 0xff);
        res[1] = (byte) 0x10;

        res[2] = (byte) (registerAddress >> 8 & 0xff);
        res[3] = (byte) (registerAddress & 0xff);

        res[4] = (byte) (count & 0xff);

        for (int i = 0; i < count; i++) {
            int d = data[i];
            int start = 5 + i * 2;
            res[start] = (byte) (d >> 8 & 0xff);
            res[start+1] = (byte) (d & 0xff);
        }

        int crc16 = CRC16.calcCrc16(res, 0, len - 2);
        res[len - 2] = (byte) (crc16 & 0xff);
        res[len - 1] = (byte) (crc16 >> 8 & 0xff);

        return res;
    }

    public static void main(String[] args) {
        // 读从机 2 的 0003，从机 2 的 0003 为 0x000a
        byte[] message = RTUMessage.readDataMessage(2, 3, 1);
        String hexString = HexBinaryUtil.byteArrayToHexString(message);
        System.out.println(hexString);

       // 写从机 2 的 0003，0004 两个数, 0003 = 0x000a, 0004= 0x001c
        byte[] message2 = RTUMessage.writeDataMessage(2, 3, 2, new int[]{0x000a, 0x001c});
        String hexString2 = HexBinaryUtil.byteArrayToHexString(message2);
        System.out.println(hexString2);
    }

}
