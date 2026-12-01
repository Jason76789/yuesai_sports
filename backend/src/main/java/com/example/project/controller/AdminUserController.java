package com.example.project.controller;

import com.example.project.common.Result;
import com.example.project.dto.DepartmentUpsertRequest;
import com.example.project.dto.UserUpsertRequest;
import com.example.project.entity.Department;
import com.example.project.service.UserService;
import com.example.project.vo.PageVO;
import com.example.project.vo.UserVO;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理员·院系与账号管理接口：/admin/departments /admin/users。
 */
@RestController
public class AdminUserController {

    private final UserService userService;

    public AdminUserController(UserService userService) {
        this.userService = userService;
    }

    /** 院系列表 */
    @GetMapping("/admin/departments")
    public Result listDepartments() {
        List<Department> list = userService.deptList();
        return Result.ok(list);
    }

    /** 新增院系 */
    @PostMapping("/admin/departments")
    public Result createDepartment(@Valid @RequestBody DepartmentUpsertRequest request) {
        return Result.ok("院系已创建", userService.createDept(request));
    }

    /** 编辑/停用院系 */
    @PutMapping("/admin/departments/{id}")
    public Result updateDepartment(@PathVariable Long id,
                                   @Valid @RequestBody DepartmentUpsertRequest request) {
        return Result.ok("院系已更新", userService.updateDept(id, request));
    }

    /** 账号分页列表 */
    @GetMapping("/admin/users")
    public Result listUsers(@RequestParam(required = false) String role,
                            @RequestParam(required = false) Long departmentId,
                            @RequestParam(required = false) String keyword,
                            @RequestParam(defaultValue = "1") int page,
                            @RequestParam(defaultValue = "10") int size) {
        PageVO<UserVO> result = userService.list(role, departmentId, keyword, page, size);
        return Result.ok(result);
    }

    /** 创建账号（初始密码为演示默认密码） */
    @PostMapping("/admin/users")
    public Result createUser(@Valid @RequestBody UserUpsertRequest request) {
        return Result.ok("账号已创建", userService.create(request));
    }

    /** 编辑/停用账号（安全资料变更递增 auth_version） */
    @PutMapping("/admin/users/{id}")
    public Result updateUser(@PathVariable Long id, @Valid @RequestBody UserUpsertRequest request) {
        return Result.ok("账号已更新", userService.update(id, request));
    }

    /** 重置密码（递增 auth_version，旧令牌全部失效） */
    @PostMapping("/admin/users/{id}/reset-password")
    public Result resetPassword(@PathVariable Long id) {
        userService.resetPassword(id);
        return Result.ok("密码已重置为初始密码", null);
    }
}
