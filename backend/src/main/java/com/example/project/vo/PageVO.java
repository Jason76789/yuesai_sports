package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 通用分页 VO：data.records + data.total。
 *
 * @param <T> 记录类型
 */
@Data
public class PageVO<T> implements Serializable {

    private static final long serialVersionUID = 1L;

    private List<T> records;

    private long total;

    public PageVO() {
    }

    public PageVO(List<T> records, long total) {
        this.records = records;
        this.total = total;
    }

    /** 从 MyBatis-Plus 分页结果构建 */
    public static <T> PageVO<T> of(com.baomidou.mybatisplus.core.metadata.IPage<T> page) {
        return new PageVO<>(page.getRecords(), page.getTotal());
    }
}
