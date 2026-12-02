package com.example.project.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 账号：运动员 / 领队 / 管理员共用。auth_version 用于旧令牌全量失效。
 */
@Data
@TableName("sys_user")
public class SysUser implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 哈希，永不返回前端 */
    private String passwordHash;

    private String realName;

    /** ATHLETE / LEADER / ADMIN */
    private String role;

    /** 运动员必填且唯一，其他角色为 NULL */
    private String studentNo;

    /** MALE / FEMALE，运动员必填 */
    private String gender;

    /** 运动员、领队必填，管理员可空 */
    private Long departmentId;

    private String phone;

    /** 1 允许登录，0 停用 */
    private Integer enabled;

    /** 停用/改密/重置/角色院系变更时同事务 +1，使旧 JWT 全部失效 */
    private Integer authVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}
