package com.fu.pets.social.identity.application.service;

import com.fu.pets.social.identity.application.CreateUserCommand;
import com.fu.pets.social.identity.application.RoleView;
import com.fu.pets.social.identity.application.UpdateUserCommand;
import com.fu.pets.social.identity.application.UserPage;
import com.fu.pets.social.identity.application.UserSearchResult;
import com.fu.pets.social.identity.application.UserView;
import com.fu.pets.social.identity.application.port.in.UserManageUseCase;
import com.fu.pets.social.identity.application.port.out.RefreshTokenRepository;
import com.fu.pets.social.identity.application.port.out.RegionRepository;
import com.fu.pets.social.identity.application.port.out.RoleRepository;
import com.fu.pets.social.identity.application.port.out.UserRepository;
import com.fu.pets.social.identity.domain.EmailConflictException;
import com.fu.pets.social.identity.domain.PhoneConflictException;
import com.fu.pets.social.identity.domain.ProtectedAdminException;
import com.fu.pets.social.identity.domain.RegistrationValidationException;
import com.fu.pets.social.identity.domain.Role;
import com.fu.pets.social.identity.domain.User;
import com.fu.pets.social.identity.domain.UserNotFoundException;
import com.fu.pets.social.identity.domain.UserStatus;
import com.fu.pets.social.identity.domain.UsernameConflictException;
import com.fu.pets.social.identity.domain.UsernameImmutableException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Admin user-management flows: search, create, edit, enable/disable, reset password and soft delete.
 * The built-in {@code admin} account is protected against disable / delete / demote; disabling or
 * deleting a user revokes all of its refresh tokens so it is kicked out immediately.
 */
@Service
public class UserManageService implements UserManageUseCase {

    private static final String ADMIN_USERNAME = "admin";
    private static final String ADMIN_ROLE_CODE = "admin";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;

    public UserManageService(UserRepository userRepository, RoleRepository roleRepository,
                             RegionRepository regionRepository, RefreshTokenRepository refreshTokenRepository,
                             PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public UserPage listUsers(String keyword, int page, int size) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100);
        UserSearchResult result = userRepository.search(keyword, safePage, safeSize);
        List<UserView> views = toViews(result.users());
        return new UserPage(views, result.total(), safePage, safeSize);
    }

    @Override
    @Transactional(readOnly = true)
    public UserView getUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        return toViews(List.of(user)).get(0);
    }

    @Override
    @Transactional
    public Long createUser(CreateUserCommand command) {
        if (userRepository.findByUsername(command.username()).isPresent()) {
            throw new UsernameConflictException();
        }
        requireNotBlank(command.avatar(), "头像不能为空");
        ensureEmailAvailable(command.email(), null);
        ensurePhoneAvailable(command.phone(), null);
        validateRegionsExist(command.provinceCode(), command.cityCode(), command.districtCode());
        validateRolesExist(command.roleIds());

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(command.username());
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setNickname(command.nickname());
        user.setAvatar(command.avatar());
        user.setPhone(command.phone());
        user.setEmail(blankToNull(command.email()));
        user.setProvinceCode(command.provinceCode());
        user.setCityCode(command.cityCode());
        user.setDistrictCode(command.districtCode());
        user.setStatus(UserStatus.ENABLED);
        user.setRoleIds(new HashSet<>(command.roleIds()));
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return userRepository.save(user).getId();
    }

    @Override
    @Transactional
    public void updateUser(Long id, UpdateUserCommand command) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        requireNotSoftDeleted(user);

        if (command.username() != null && !command.username().equals(user.getUsername())) {
            throw new UsernameImmutableException();
        }
        requireNotBlank(command.avatar(), "头像不能为空");
        ensureEmailAvailable(command.email(), id);
        ensurePhoneAvailable(command.phone(), id);
        validateRegionsExist(command.provinceCode(), command.cityCode(), command.districtCode());
        validateRolesExist(command.roleIds());
        protectAdminRole(user, command.roleIds());

        user.setNickname(command.nickname());
        user.setAvatar(command.avatar());
        user.setPhone(command.phone());
        user.setEmail(blankToNull(command.email()));
        user.setProvinceCode(command.provinceCode());
        user.setCityCode(command.cityCode());
        user.setDistrictCode(command.districtCode());
        user.setUpdatedAt(LocalDateTime.now());

        userRepository.update(user);
        userRepository.replaceUserRoles(id, new HashSet<>(command.roleIds()));
    }

    @Override
    @Transactional
    public void disableUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        protectAdmin(user);
        requireNotSoftDeleted(user);
        user.setStatus(UserStatus.DISABLED);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.update(user);
        refreshTokenRepository.revokeAllByUserId(id);
    }

    @Override
    @Transactional
    public void enableUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        requireNotSoftDeleted(user);
        user.setStatus(UserStatus.ENABLED);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.update(user);
    }

    @Override
    @Transactional
    public void resetPassword(Long id, String newPassword) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        requireNotSoftDeleted(user);
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.update(user);
    }

    @Override
    @Transactional
    public void deleteUser(Long id) {
        User user = userRepository.findById(id).orElseThrow(UserNotFoundException::new);
        protectAdmin(user);
        user.setStatus(UserStatus.SOFT_DELETED);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.update(user);
        refreshTokenRepository.revokeAllByUserId(id);
    }

    private List<UserView> toViews(List<User> users) {
        Set<Long> userIds = users.stream().map(User::getId).collect(java.util.stream.Collectors.toSet());
        Map<Long, List<Role>> rolesByUser = userRepository.findRolesByUserIds(userIds);

        Set<String> regionCodes = new HashSet<>();
        users.forEach(user -> {
            addIfNotBlank(regionCodes, user.getProvinceCode());
            addIfNotBlank(regionCodes, user.getCityCode());
            addIfNotBlank(regionCodes, user.getDistrictCode());
        });
        Map<String, String> regionNames = regionRepository.findNamesByCodes(regionCodes);

        return users.stream().map(user -> {
            List<RoleView> roles = rolesByUser.getOrDefault(user.getId(), List.of()).stream()
                    .map(role -> new RoleView(role.getId(), role.getCode(), role.getName()))
                    .toList();
            return new UserView(
                    user.getId(),
                    user.getUsername(),
                    user.getNickname(),
                    user.getAvatar(),
                    user.getPhone(),
                    user.getEmail(),
                    user.getProvinceCode(),
                    regionNames.get(user.getProvinceCode()),
                    user.getCityCode(),
                    regionNames.get(user.getCityCode()),
                    user.getDistrictCode(),
                    regionNames.get(user.getDistrictCode()),
                    roles,
                    user.getStatus(),
                    user.getCreatedAt(),
                    user.getUpdatedAt()
            );
        }).toList();
    }

    private void validateRegionsExist(String provinceCode, String cityCode, String districtCode) {
        if (!regionRepository.existsByCode(provinceCode)
                || !regionRepository.existsByCode(cityCode)
                || !regionRepository.existsByCode(districtCode)) {
            throw new RegistrationValidationException("省市区无效");
        }
    }

    private void requireNotBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new RegistrationValidationException(message);
        }
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    private void ensureEmailAvailable(String email, Long excludeUserId) {
        if (email == null || email.isBlank()) {
            return;
        }
        userRepository.findByEmail(email).ifPresent(existing -> {
            if (excludeUserId == null || !excludeUserId.equals(existing.getId())) {
                throw new EmailConflictException();
            }
        });
    }

    private void ensurePhoneAvailable(String phone, Long excludeUserId) {
        userRepository.findByPhone(phone).ifPresent(existing -> {
            if (excludeUserId == null || !excludeUserId.equals(existing.getId())) {
                throw new PhoneConflictException();
            }
        });
    }

    private void validateRolesExist(List<Long> roleIds) {
        if (roleIds == null || roleIds.isEmpty()) {
            throw new RegistrationValidationException("请至少分配一个角色");
        }
        for (Long roleId : roleIds) {
            if (roleRepository.findById(roleId).isEmpty()) {
                throw new RegistrationValidationException("角色不存在");
            }
        }
    }

    private void protectAdmin(User user) {
        if (isProtectedAdmin(user)) {
            throw new ProtectedAdminException();
        }
    }

    private void protectAdminRole(User user, List<Long> roleIds) {
        if (!isProtectedAdmin(user)) {
            return;
        }
        Long adminRoleId = roleRepository.findByCode(ADMIN_ROLE_CODE)
                .map(Role::getId)
                .orElseThrow(() -> new IllegalStateException("Preset role '" + ADMIN_ROLE_CODE + "' is missing"));
        if (!roleIds.contains(adminRoleId)) {
            throw new ProtectedAdminException();
        }
    }

    private void requireNotSoftDeleted(User user) {
        if (user.getStatus() == UserStatus.SOFT_DELETED) {
            throw new RegistrationValidationException("软删除用户不可操作");
        }
    }

    private boolean isProtectedAdmin(User user) {
        return ADMIN_USERNAME.equals(user.getUsername());
    }

    private void addIfNotBlank(Set<String> codes, String code) {
        if (code != null && !code.isBlank()) {
            codes.add(code);
        }
    }
}
