package com.mahadev.srms.auth.service;

import com.mahadev.srms.auth.dto.UserCreateRequest;
import com.mahadev.srms.auth.dto.UserResponse;
import com.mahadev.srms.auth.dto.UserUpdateRequest;
import com.mahadev.srms.auth.entity.AppUser;
import com.mahadev.srms.auth.entity.UserRole;
import com.mahadev.srms.auth.repository.AppUserRepository;
import com.mahadev.srms.common.exception.BusinessRuleException;
import com.mahadev.srms.common.exception.DuplicateResourceException;
import com.mahadev.srms.common.exception.ResourceNotFoundException;
import com.mahadev.srms.employee.entity.Employee;
import com.mahadev.srms.employee.service.EmployeeLeftEvent;
import com.mahadev.srms.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** The owner's management of logins: adding, changing role, switching off and resetting passwords. */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final AppUserRepository userRepository;
    private final EmployeeService employeeService;
    private final PasswordEncoder passwordEncoder;
    private final LoginSessions loginSessions;

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return userRepository.findAllByOrderByFullNameAscIdAsc().stream().map(UserResponse::of).toList();
    }

    @Transactional
    public UserResponse create(UserCreateRequest r) {
        String username = r.username().trim().toLowerCase(Locale.ROOT);
        if (userRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new DuplicateResourceException("The username " + username + " is already taken");
        }
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setFullName(r.fullName().trim());
        user.setRole(r.role());
        user.setEmployee(employeeFor(user, r.employeeId(), true));
        user.setPasswordHash(passwordEncoder.encode(r.password()));
        userRepository.save(user);
        log.info("Login '{}' added with role {}", username, r.role());
        return UserResponse.of(user);
    }

    /** @param currentUsername the owner making the change, who cannot lock themselves out */
    @Transactional
    public UserResponse update(Long id, UserUpdateRequest r, String currentUsername) {
        AppUser user = getEntity(id);
        if (isSelf(user, currentUsername) && (!r.active() || r.role() != UserRole.ADMIN)) {
            throw new BusinessRuleException("You can't switch off your own login or change your own role");
        }
        boolean accessChanged = user.getRole() != r.role() || (user.isActive() && !r.active());
        user.setEmployee(employeeFor(user, r.employeeId(), r.active()));
        user.setFullName(r.fullName().trim());
        user.setRole(r.role());
        user.setActive(r.active());
        if (accessChanged) {
            loginSessions.endAfterCommit(user);
        }
        log.info("Login '{}' updated: role {}, active {}", user.getUsername(), r.role(), r.active());
        return UserResponse.of(user);
    }

    /** Sets a new password, unlocks the login and logs it out everywhere. */
    @Transactional
    public void resetPassword(Long id, String newPassword, String currentUsername) {
        AppUser user = getEntity(id);
        if (isSelf(user, currentUsername)) {
            throw new BusinessRuleException("Use Change password in the top-right menu for your own login");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setFailedLoginAttempts(0);
        user.setLockedUntil(null);
        loginSessions.endAfterCommit(user);
        log.info("Password of login '{}' was reset by '{}'", user.getUsername(), currentUsername);
    }

    /** Runs inside the transaction that marks the employee as left. Rejoining does not switch the login back on. */
    @EventListener
    @Transactional
    public void onEmployeeLeft(EmployeeLeftEvent event) {
        userRepository.findByEmployeeId(event.employeeId()).filter(AppUser::isActive).ifPresent(user -> {
            user.setActive(false);
            loginSessions.endAfterCommit(user);
            log.info("Login '{}' switched off: employee {} has left", user.getUsername(), event.employeeId());
        });
    }

    private Employee employeeFor(AppUser user, Long employeeId, boolean active) {
        if (employeeId == null) {
            return null;
        }
        Employee employee = employeeService.getEntity(employeeId);
        if (active && !employee.isActive()) {
            throw new BusinessRuleException(employee.getFullName() + " has left and cannot have an active login");
        }
        userRepository.findByEmployeeId(employeeId).filter(other -> !Objects.equals(other.getId(), user.getId()))
                .ifPresent(other -> {
                    throw new DuplicateResourceException(employee.getFullName() + " already has the login "
                            + other.getUsername());
                });
        return employee;
    }

    private static boolean isSelf(AppUser user, String currentUsername) {
        return user.getUsername().equalsIgnoreCase(currentUsername);
    }

    private AppUser getEntity(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
