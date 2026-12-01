package com.example.project.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 审核分布载体。
 */
@Data
public class ReviewDistDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String status;

    private Long count;
}
