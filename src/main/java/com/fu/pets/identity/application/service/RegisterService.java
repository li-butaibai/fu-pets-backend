package com.fu.pets.identity.application.service;

import com.fu.pets.identity.application.RegisterCommand;
import com.fu.pets.identity.application.port.in.RegisterUseCase;
import com.fu.pets.identity.application.port.out.RegionRepository;
import com.fu.pets.identity.application.port.out.RoleRepository;
import com.fu.pets.identity.application.port.out.UserRepository;
import com.fu.pets.identity.domain.RegistrationValidationException;
import com.fu.pets.identity.domain.Role;
import com.fu.pets.identity.domain.User;
import com.fu.pets.identity.domain.UserStatus;
import com.fu.pets.identity.domain.UsernameConflictException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Set;

/**
 * Self-service registration: uniqueness check, region-code existence check, then create an ENABLED
 * user with a BCrypt password hash bound to the preset {@code user} role. Does not sign the user in.
 */
@Service
public class RegisterService implements RegisterUseCase {

    private static final String PRESET_USER_ROLE_CODE = "user";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RegionRepository regionRepository;
    private final PasswordEncoder passwordEncoder;

    public RegisterService(UserRepository userRepository, RoleRepository roleRepository,
                           RegionRepository regionRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.regionRepository = regionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void register(RegisterCommand command) {
        if (userRepository.findByUsername(command.username()).isPresent()) {
            throw new UsernameConflictException();
        }
        validateRegionsExist(command);

        Role userRole = roleRepository.findByCode(PRESET_USER_ROLE_CODE)
                .orElseThrow(() -> new IllegalStateException("Preset role '" + PRESET_USER_ROLE_CODE + "' is missing"));

        LocalDateTime now = LocalDateTime.now();
        User user = new User();
        user.setUsername(command.username());
        user.setPasswordHash(passwordEncoder.encode(command.password()));
        user.setNickname(command.nickname());
        user.setProvinceCode(command.provinceCode());
        user.setCityCode(command.cityCode());
        user.setDistrictCode(command.districtCode());
        user.setStatus(UserStatus.ENABLED);
        user.setRoleIds(Set.of(userRole.getId()));
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        userRepository.save(user);
    }

    private void validateRegionsExist(RegisterCommand command) {
        if (!regionRepository.existsByCode(command.provinceCode())
                || !regionRepository.existsByCode(command.cityCode())
                || !regionRepository.existsByCode(command.districtCode())) {
            throw new RegistrationValidationException("省市区无效");
        }
    }
}
