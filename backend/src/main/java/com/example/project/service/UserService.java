package com.example.project.service;

import com.example.project.dto.DepartmentUpsertRequest;
import com.example.project.dto.ProfileUpdateRequest;
import com.example.project.dto.UserUpsertRequest;
import com.example.project.entity.Department;
import com.example.project.vo.PageVO;
import com.example.project.vo.UserVO;

/**
 * 账号与院系管理服务。
 */
public interface UserService {

    /** 账号分页列表（筛选：角色/院系/姓名关键字） */
    PageVO<UserVO> list(String role, Long departmentId, String keyword, int page, int size);

    /** 创建账号（按角色校验必填项，空串转 NULL） */
    UserVO create(UserUpsertRequest request);

    /** 编辑账号：角色/院系/停用变更同事务递增 auth_version；运动员有有效报名时禁改院系/学号/性别 */
    UserVO update(Long id, UserUpsertRequest request);

    /** 重置密码为默认演示密码并递增 auth_version */
    void resetPassword(Long id);

    /** 修改本人联系方式 */
    void updateProfile(ProfileUpdateRequest request);

    /** 院系列表（按 ID 升序） */
    java.util.List<Department> deptList();

    /** 新增院系 */
    Department createDept(DepartmentUpsertRequest request);

    /** 编辑/停用院系 */
    Department updateDept(Long id, DepartmentUpsertRequest request);
}
