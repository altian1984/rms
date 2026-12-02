package com.dao.task.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskLimitStatusDTO {

    List<String> ids;

    boolean disabled = false;
}
