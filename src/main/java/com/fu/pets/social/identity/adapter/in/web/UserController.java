package com.fu.pets.social.identity.adapter.in.web;

import com.fu.pets.social.identity.application.CreateUserCommand;
import com.fu.pets.social.identity.application.UpdateUserCommand;
import com.fu.pets.social.identity.application.UserPage;
import com.fu.pets.social.identity.application.port.in.UserManageUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST adapter for admin user management. Every endpoint requires the {@code user:manage}
 * authority, enforced by the security filter chain.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserManageUseCase userManageUseCase;

    public UserController(UserManageUseCase userManageUseCase) {
        this.userManageUseCase = userManageUseCase;
    }

    @GetMapping
    public PageResponse<UserResponse> list(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "10") int size,
                                           @RequestParam(required = false) String keyword) {
        UserPage result = userManageUseCase.listUsers(keyword, page, size);
        return new PageResponse<>(
                result.items().stream().map(UserResponse::from).toList(),
                result.total(),
                result.page(),
                result.pageSize()
        );
    }

    @PostMapping
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        Long id = userManageUseCase.createUser(new CreateUserCommand(
                request.username(),
                request.password(),
                request.nickname(),
                request.avatar(),
                request.phone(),
                request.email(),
                request.provinceCode(),
                request.cityCode(),
                request.districtCode(),
                request.roleIds()
        ));
        return UserResponse.from(userManageUseCase.getUser(id));
    }

    @GetMapping("/{id}")
    public UserResponse get(@PathVariable Long id) {
        return UserResponse.from(userManageUseCase.getUser(id));
    }

    @PutMapping("/{id}")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        userManageUseCase.updateUser(id, new UpdateUserCommand(
                request.username(),
                request.nickname(),
                request.avatar(),
                request.phone(),
                request.email(),
                request.provinceCode(),
                request.cityCode(),
                request.districtCode(),
                request.roleIds()
        ));
        return UserResponse.from(userManageUseCase.getUser(id));
    }

    @PostMapping("/{id}/disable")
    public ApiResponse<Void> disable(@PathVariable Long id) {
        userManageUseCase.disableUser(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/enable")
    public ApiResponse<Void> enable(@PathVariable Long id) {
        userManageUseCase.enableUser(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/reset-password")
    public ApiResponse<Void> resetPassword(@PathVariable Long id,
                                           @Valid @RequestBody ResetPasswordRequest request) {
        userManageUseCase.resetPassword(id, request.newPassword());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        userManageUseCase.deleteUser(id);
        return ApiResponse.ok(null);
    }
}
