package com.dao.cbs;

import com.dao.DaoApplication;
import com.dao.dto.base.vda5050.OrderEdge;
import com.dao.dto.base.vda5050.OrderNode;
import com.dao.mapc.model.LineSourceData;
import com.dao.mapf.pojo.map.GraphMap;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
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
            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost());
        }
        return graphMap;
    }

    public static GraphMap getGraphMap2Floor() {
        GraphMap graphMap = new GraphMap();
        String lineSourceDataString = readLineSourceDataString2Floor();

        Type mapType = new TypeToken<Map<String, LineSourceData>>() {}.getType();
        Map<String, LineSourceData> map = gson.fromJson(lineSourceDataString, mapType);

        // 使用 Map
        assert map != null;

        for (Map.Entry<String, LineSourceData> entry : map.entrySet()) {
            String key = entry.getKey();
            LineSourceData value = entry.getValue();
            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost());
        }
        return graphMap;
    }

    public static GraphMap getGraphMap2() {
        GraphMap graphMap = new GraphMap();
        String lineSourceDataString = readLineSourceDataString2();

        Type mapType = new TypeToken<Map<String, LineSourceData>>() {}.getType();
        Map<String, LineSourceData> map = gson.fromJson(lineSourceDataString, mapType);

        // 使用 Map
        assert map != null;

        for (Map.Entry<String, LineSourceData> entry : map.entrySet()) {
            String key = entry.getKey();
            LineSourceData value = entry.getValue();
            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost());
        }
        return graphMap;
    }

    public static GraphMap getGraphMap15() {
        GraphMap graphMap = new GraphMap();
        String lineSourceDataString = readLineSourceDataString15();

        Type mapType = new TypeToken<Map<String, LineSourceData>>() {}.getType();
        Map<String, LineSourceData> map = gson.fromJson(lineSourceDataString, mapType);

        // 使用 Map
        assert map != null;

        for (Map.Entry<String, LineSourceData> entry : map.entrySet()) {
            String key = entry.getKey();
            LineSourceData value = entry.getValue();
            graphMap.addLine(value.getSource(), value.getTarget(), value.getCost());
        }
        return graphMap;
    }

    public static String readLineSourceDataString() {
        return readFileFromResources("lineData01.json");
    }

    public static String readLineSourceDataString2Floor() {
        return readFileFromResources("lineData2Floor.json");
    }

    public static String readLineSourceDataString2() {
        return readFileFromResources("lineData2.json");
    }

    public static String readLineSourceDataString15() {
        return readFileFromResources("lineData15.json");
    }

    public static String readPathActionString() {
        return readFileFromResources("pathActionData.json");
    }

    public static String readFileFromResources(String fileName) {
        // 获取当前类加载器
        ClassLoader classLoader = DaoApplication.class.getClassLoader();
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
