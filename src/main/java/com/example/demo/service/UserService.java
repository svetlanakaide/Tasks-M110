package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.user.*;
import com.example.demo.entity.User;
import com.example.demo.enums.ProjectRole;
import com.example.demo.enums.SystemRole;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.ProjectMemberRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProjectMemberRepository memberRepository;

    @Transactional(readOnly = true)
    public List<UserShortResponse> getUsers() {
        return userRepository.findAll().stream().map(Mapper::user).toList();
    }

    @Transactional(readOnly = true)
    public List<UserShortResponse> getAdministrators() {
        return userRepository.findAll().stream()
                .filter(user -> user.getSystemRole() == SystemRole.ADMIN)
                .map(Mapper::user).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getMyProfile(User current) {
        return Mapper.userFull(load(current.getId()));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return Mapper.userFull(load(id));
    }

    @Transactional
    public UserResponse updateMyProfile(User current, UpdateUserRequest request) {
        User user = load(current.getId());
        if (request.username() != null && !request.username().equals(user.getUsername())) {
            throw Errors.badRequest("Смена username недоступна");
        }
        if (request.email() != null && !request.email().equals(user.getEmail())) {
            if (userRepository.existsByEmail(request.email())) {
                throw Errors.conflict("Email уже зарегистрирован");
            }
            user.setEmail(request.email());
        }
        return Mapper.userFull(user);
    }

    @Transactional
    public void changePassword(User current, ChangePasswordRequest request) {
        User user = load(current.getId());
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw Errors.badRequest("Текущий пароль указан неверно");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
    }

    @Transactional
    public UserResponse changeSystemRole(User actor, Long id, ChangeSystemRoleRequest request) {
        if (actor.getId().equals(id)) {
            throw Errors.badRequest("Изменение собственной роли запрещено");
        }
        User user = load(id);
        if (user.getSystemRole() == SystemRole.ADMIN && request.systemRole() == SystemRole.USER
                && memberRepository.existsByUser_IdAndRole(id, ProjectRole.PROJECT_MANAGER)) {
            throw Errors.conflict("Админ ведёт проекты: сначала передайте владение и удалите его из проектов");
        }
        user.setSystemRole(request.systemRole());
        return Mapper.userFull(user);
    }

    private User load(Long id) {
        return userRepository.findById(id).orElseThrow(() -> Errors.notFound("Пользователь не найден"));
    }

    @Transactional(readOnly = true)
    public UserRolesResponse getRoles(Long userId) {
        return new UserRolesResponse(new TreeSet<>(load(userId).getWorkRoles()));
    }

    @Transactional
    public UserRolesResponse updateMyRoles(User current, UpdateMyRolesRequest request) {
        User user = load(current.getId());
        if (user.getSystemRole() == SystemRole.ADMIN) {
            throw Errors.badRequest("Администратору личные роли не нужны: в проектах он project manager");
        }
        Set<ProjectRole> roles = request.roles();
        if (roles.contains(ProjectRole.PROJECT_MANAGER)) {
            throw Errors.badRequest("Роль project manager выдаёт только администратор");
        }
        for (ProjectRole old : user.getWorkRoles()) {
            if (!roles.contains(old) && memberRepository.existsByUser_IdAndRole(user.getId(), old)) {
                throw Errors.conflict("Роль " + old + " используется в проекте: сначала смените её в проекте");
            }
        }
        user.getWorkRoles().clear();
        user.getWorkRoles().addAll(roles);
        return new UserRolesResponse(new TreeSet<>(user.getWorkRoles()));
    }
}