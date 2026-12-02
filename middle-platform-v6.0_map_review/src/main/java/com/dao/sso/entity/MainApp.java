package com.dao.sso.entity;

import com.dao.entity.common.BaseEntity;
import com.dao.sso.dto.SubAppDTO;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;

import java.util.List;
import java.util.Map;

/**
 * @author wangrifeng
 * @description:
 * @date 2020/07/20
 */

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MainApp extends BaseEntity {

    @Id
    private String id;

    private  String name;

    private String  moduleCode;

    private String webAddress;

    private String copyRight;

    private String logo;

    private List<SubAppDTO> subModelList;

    private Map<String,String> nameSpaceMap;
}
