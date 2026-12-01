package com.example.project.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 场地创建/编辑请求。
 */
@Data
public class VenueUpsertRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "场地名称不能为空")
    @Size(max = 100, message = "场地名称不能超过 100 字")
    private String name;

    @NotBlank(message = "场地类型不能为空")
    @Pattern(regexp = "TRACK|FIELD", message = "场地类型不合法")
    private String type;

    /** TRACK 必填正整数；FIELD 可空 */
    @Min(value = 1, message = "道数必须大于 0")
    @Max(value = 24, message = "道数不能超过 24")
    private Integer laneCount;

    @Size(max = 200, message = "位置说明不能超过 200 字")
    private String location;

    /** 停用标记（编辑时使用） */
    private Integer enabled;
}
