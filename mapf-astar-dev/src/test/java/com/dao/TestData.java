package com.dao;

import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.model.LineSourceData;
import com.dao.mapf.pojo.map.GraphMap;
import com.dao.mapf.pojo.map.LineType;
import com.dao.matrixMap.entity.Relation;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * @author Jie.Tan
 * @date 2025/1/15 11:00
 */
public class TestData {

    public static Gson gson = new Gson();

    public static List<OrderNode> getTestOrderNodes() {
        JsonObject jsonObject = new JsonObject(Objects.requireNonNull(readPathActionString()));
        JsonArray jsonArray = jsonObject.getJsonArray("orderNodes");
        Type listType = new TypeToken<List<OrderNode>>() {}.getType();
        List<OrderNode> list = gson.fromJson(jsonArray.toString(), listType);
        return list;
    }

    public static List<OrderEdge> getTestOrderEdges() {
        JsonObject jsonObject = new JsonObject(Objects.requireNonNull(readPathActionString()));
        JsonArray jsonArray = jsonObject.getJsonArray("orderEdges");
        Type listType = new TypeToken<List<OrderEdge>>() {
        }.getType();
        List<OrderEdge> list = gson.fromJson(jsonArray.toString(), listType);
        return list;
    }

    public static GraphMap getGraphMap() {
        GraphMap graphMap = new GraphMap();
        String lineSourceDataString = readLineSourceDataString();

        Type mapType = new TypeToken<Map<String, LineSourceData>>() {}.getType();
        Map<String, LineSourceData> map = gson.fromJson(lineSourceDataString, mapType);

        // 使用 Map
        assert map != null;

        for (Map.Entry<String, LineSourceData> entry : map.entrySet()) {
            String key = entry.getKey();
            LineSourceData value = entry.getValue();
//            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost());
            Relation relation = new Relation();
            relation.setRelationId(key);
            relation.setSource(value.getSource().getId());
            relation.setTarget(value.getTarget().getId());

            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost(),-1,-1,value.getSource().getId()+"_"+value.getTarget().getId(), LineType.STRAIGHT_LINE,null,relation);

        }
        return graphMap;
    }

    public static String readLineSourceDataString() {
        return readFileFromResources("lineData5.json");
    }

    public static String readPathActionString() {
        return readFileFromResources("pathActionData.json");
    }

    public static String readFileFromResources(String fileName) {
        // 获取当前类加载器
        ClassLoader classLoader = MainTest.class.getClassLoader();
        // 尝试加载文件
        try (InputStream inputStream = classLoader.getResourceAsStream(fileName)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("File not found: " + fileName);
            }
            // 使用BufferedReader读取文件并转换为String
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
                return reader.lines().collect(Collectors.joining(System.lineSeparator()));
            }
        } catch (IOException e) {
            throw new RuntimeException("Error reading file: " + fileName, e);
        }
    }


}
