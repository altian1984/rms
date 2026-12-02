package com.dao.entity.resource;

import lombok.Data;

@Data
public class MemberDTO {
    //成员唯一Id（载具唯一Id，车唯一Id）
    private String memberId;

    //优先级
    private Integer priority;

}
