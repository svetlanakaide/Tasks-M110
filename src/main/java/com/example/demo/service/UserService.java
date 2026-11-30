package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.user.*;
import com.example.demo.entity.User;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<UserShortResponse> getUsers() {
        return userRepository.findAll().stream().map(Mapper::user).toList();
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
            if (userRepository.existsByUsername(request.username())) {
                throw Errors.conflict("Username уже занят");
            }
            user.setUsername(request.username());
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
        user.setSystemRole(request.systemRole());
        return Mapper.userFull(user);
    }

    private User load(Long id) {
        return userRepository.findById(id).orElseThrow(() -> Errors.notFound("Пользователь не найден"));
    }
}