package com.dao.util;

import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.traffic.PathActionTask;
import jodd.util.Base64;
import jodd.util.StringUtil;
import org.bson.types.ObjectId;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.*;

/**
 * @author：wangrifeng
 * @date: 2020/4/23
 */
public class CompressionUtil {
    public static enum Level {

        /**
         * Compression level for no compression.
         */
        NO_COMPRESSION(0),

        /**
         * Compression level for fastest compression.
         */
        BEST_SPEED(1),

        /**
         * Compression level for best compression.
         */
        BEST_COMPRESSION(9),

        /**
         * Default compression level.
         */
        DEFAULT_COMPRESSION(-1);

        private int level;

        Level(

                int level) {
            this.level = level;
        }

        public int getLevel() {
            return level;
        }
    }

    private static final int BUFFER_SIZE = 4 * 1024;

    public static String compressAndEncodeString(String str) {
        GZIPOutputStream gos = null;
        String compressed = null;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            // create deflater without header
            gos = new GZIPOutputStream(out);
            gos.write(str.getBytes());
            gos.close();
            byte[] result = out.toByteArray();
            out.close();

            compressed = Base64.encodeToString(result);
        } catch(IOException e) {
            System.out.println("could not compress data: " + e);
        }
        return compressed;
    }

    public static byte[] compressAndEncodeByte(String str) {
        GZIPOutputStream gos = null;
        byte[] compressed = null;
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            // create deflater without header
            gos = new GZIPOutputStream(out);
            gos.write(str.getBytes());
            gos.close();
            byte[] result = out.toByteArray();
            out.close();

            compressed = Base64.encodeToByte(result);
        } catch(IOException e) {
            System.out.println("could not compress data: " + e);
        }
        return compressed;
    }


    public static byte[] compress(byte[] data, Level level) throws IOException {

        Deflater deflater = new Deflater();
        // set compression level
        deflater.setLevel(level.getLevel());
        deflater.setInput(data);

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream(data.length);

        deflater.finish();
        byte[] buffer = new byte[BUFFER_SIZE];
        while (!deflater.finished()) {
            int count = deflater.deflate(buffer); // returns the generated code... index
            outputStream.write(buffer, 0, count);
        }
        byte[] output = outputStream.toByteArray();
        outputStream.close();
        return output;
    }

    public static byte[] decompress(byte[] data) throws IOException,
            DataFormatException {
        Inflater inflater = new Inflater();
        inflater.setInput(data);

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream(
                data.length);
        byte[] buffer = new byte[BUFFER_SIZE];
        while (!inflater.finished()) {
            int count = inflater.inflate(buffer);
            outputStream.write(buffer, 0, count);
        }
        byte[] output = outputStream.toByteArray();
        outputStream.close();
        return output;
    }

    public static String decodeAndDecompress(String message) throws IOException {
        String l = Base64.decodeToString(message);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(l.getBytes());
        GZIPInputStream gzipInputStream = new GZIPInputStream(inputStream);
        byte[] buffer = new byte[256];
        int n;
        while ((n = gzipInputStream.read(buffer)) >= 0) {
            outputStream.write(buffer, 0, n);
        }
        return outputStream.toString("UTF-8");
    }

    public static void main(String[] args) throws IOException, DataFormatException {
        List<PathActionTask> pathActionTaskList = new ArrayList<>();
        for(int i = 0;i < 10;i++){
            PathActionTask pathActionTask = new PathActionTask();
            pathActionTask.setTaskId(ObjectId.get().toString());
            List<OrderNode> orderNodes = new ArrayList<>();
            List<OrderEdge> orderEdges = new ArrayList<>();
            for(int j = 0;j < 10;j++){
                OrderNode orderNode = new OrderNode();
                orderNode.setSequenceId(j+1);
                orderNodes.add(orderNode);
                if(j < 9){
                    OrderEdge orderEdge = new OrderEdge();
                    orderEdge.setSequenceId(j+1);
                    orderEdges.add(orderEdge);
                }
            }
            pathActionTask.setOrderNodes(orderNodes);
            pathActionTask.setOrderEdges(orderEdges);
            pathActionTaskList.add(pathActionTask);
        }
        String s = compress(Util.GSON.toJson(pathActionTaskList));
        System.out.println(s);
        System.out.println(decompress(s));
    }

    /**
     * 压缩 字符串
     *
     * @param str
     * 压缩的字符串
     * @return 压缩后的字符串
     */
    public static String compress(String str) throws IOException {
        if (StringUtil.isEmpty (str)) {
            return str;
        }
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        GZIPOutputStream os = new GZIPOutputStream(bos); // 使用默认缓冲区大小创建新的输出流
        os.write(str.getBytes()); // 写入输出流
        os. close ();
        bos.close();
        byte[] bs = bos.toByteArray();
        return new String(bs, StandardCharsets.ISO_8859_1); // 通过解码字节将缓冲区内容转换为字符串
    }

    /**
     * 解压缩字符串
     *
     * @param str
     * 解压缩的字符串
     * @return 解压后的字符串
     */

    public static String decompress(String str) throws IOException {
        if (StringUtil.isEmpty(str)) {
            return str;
        }
        ByteArrayInputStream bis = new ByteArrayInputStream(str.getBytes(StandardCharsets.ISO_8859_1));
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        GZIPInputStream is = new GZIPInputStream(bis); // 使用默认缓冲区大小创建新的输入流
        byte[] buf = new byte[1024];
        int len = 0;
        while ((len = is.read(buf)) != -1) {
            // 将未压缩数据读入字节数组
            // 将指定 byte 数组中从偏移量 off 开始的 len 个字节写入此byte数组输出流
            bos.write(buf, 0, len);
        }
        is.close();
        bis.close();
        bos.close();
        return new String(bos.toByteArray()); // 通过解码字节将缓冲区内容转换为字符串
    }
}
