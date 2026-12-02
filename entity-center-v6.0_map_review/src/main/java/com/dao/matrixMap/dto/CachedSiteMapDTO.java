package com.dao.matrixMap.dto;



import com.dao.matrixMap.entity.Layout;
import com.dao.util.JsonUtils;
import org.springframework.util.DigestUtils;

public class CachedSiteMapDTO {
    Layout map;
    String md5;

    public CachedSiteMapDTO() {
    }

    public CachedSiteMapDTO(Layout map) {
        this.map = map;
        this.md5 = DigestUtils.md5DigestAsHex(JsonUtils.toJson(map).getBytes());
    }

    public Layout getMap() {
        return map;
    }

    public void setMap(Layout map) {
        this.map = map;
        this.md5 = DigestUtils.md5DigestAsHex(JsonUtils.toJson(map).getBytes());
    }

    public String getMd5() {
        return md5;
    }
}
