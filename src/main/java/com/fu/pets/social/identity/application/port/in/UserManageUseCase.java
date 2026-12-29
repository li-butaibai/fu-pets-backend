package com.fu.pets.social.identity.application.port.in;

import com.fu.pets.social.identity.application.CreateUserCommand;
import com.fu.pets.social.identity.application.UpdateUserCommand;
import com.fu.pets.social.identity.application.UserPage;
import com.fu.pets.social.identity.application.UserView;

/**
 * Inbound port for admin user management: search, create, edit, enable/disable, reset password and
 * soft delete. All operations are gated by the {@code user:manage} authority at the web boundary.
 */
public interface UserManageUseCase {

    UserPage listUsers(String keyword, int page, int size);

    UserView getUser(Long id);

    Long createUser(CreateUserCommand command);

    void updateUser(Long id, UpdateUserCommand command);

    void disableUser(Long id);

    void enableUser(Long id);

    void resetPassword(Long id, String newPassword);

    void deleteUser(Long id);
}
