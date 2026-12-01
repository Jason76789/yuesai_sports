package com.example.project.vo;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 公告 VO。
 */
@Data
public class AnnouncementVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long meetId;

    private String title;

    private String content;

    private String status;

    private String publisherName;

    private LocalDateTime publishedAt;

    private LocalDateTime createTime;
}
