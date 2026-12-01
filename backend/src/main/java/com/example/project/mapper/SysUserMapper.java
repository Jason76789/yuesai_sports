package com.example.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.project.entity.SysUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 账号 Mapper：认证专用查询只取登录/校验所需字段。
 */
public interface SysUserMapper extends BaseMapper<SysUser> {

    /** 按用户名查认证信息（含密码哈希、启用状态、auth_version） */
    @Select("SELECT * FROM sys_user WHERE username = #{username}")
    SysUser selectAuthByUsername(@Param("username") String username);

    /** 按 ID 查认证信息（过滤器每次请求校验账号当前状态与版本） */
    @Select("SELECT * FROM sys_user WHERE id = #{id}")
    SysUser selectAuthById(@Param("id") Long id);
}
