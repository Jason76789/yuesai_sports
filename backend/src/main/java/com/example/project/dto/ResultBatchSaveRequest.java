package com.example.project.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 批量成绩录入请求：整批成功或全回滚；不接受派生字段（rankNo/points/recordBroken）。
 */
@Data
public class ResultBatchSaveRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Valid
    @NotEmpty(message = "成绩列表不能为空")
    private List<ResultItem> items;
}
