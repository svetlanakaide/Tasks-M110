package com.example.demo.controller;

import com.example.demo.dto.skill.UserSkillRequest;
import com.example.demo.dto.skill.UserSkillResponse;
import com.example.demo.dto.user.*;
import com.example.demo.security.CustomUserDetails;
import com.example.demo.service.UserService;
import com.example.demo.service.UserSkillService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final UserSkillService userSkillService;

    public UserController(UserService userService, UserSkillService userSkillService) {
        this.userService = userService;
        this.userSkillService = userSkillService;
    }

    @GetMapping
    public ResponseEntity<List<UserShortResponse>> getUsers() {
        return ResponseEntity.ok(userService.getUsers());
    }

    @GetMapping("/admins")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserShortResponse>> getAdministrators() {
        return ResponseEntity.ok(userService.getAdministrators());
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getMyProfile(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(userService.getMyProfile(userDetails.getUser()));
    }

    @PutMapping("/me")
    public ResponseEntity<UserResponse> updateMyProfile(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateUserRequest request) {
        return ResponseEntity.ok(userService.updateMyProfile(userDetails.getUser(), request));
    }

    @PutMapping("/me/password")
    public ResponseEntity<Void> changeMyPassword(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangePasswordRequest request) {
        userService.changePassword(userDetails.getUser(), request);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/skills")
    public ResponseEntity<List<UserSkillResponse>> getMySkills(
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(userSkillService.getUserSkills(userDetails.getUser().getId()));
    }

    @PutMapping("/me/skills")
    public ResponseEntity<List<UserSkillResponse>> updateMySkills(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestBody List<UserSkillRequest> requests) {
        return ResponseEntity.ok(userSkillService.updateUserSkills(userDetails.getUser().getId(), requests));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == principal.user.id")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }

    @GetMapping("/{id}/public")
    public ResponseEntity<PublicUserResponse> getPublicUser(@PathVariable Long id) {
        UserResponse user = userService.getUserById(id);
        return ResponseEntity.ok(new PublicUserResponse(user.id(), user.username(), userSkillService.getUserSkills(id)));
    }

    @PatchMapping("/{id}/role")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserResponse> changeSystemRole(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody ChangeSystemRoleRequest request) {
        return ResponseEntity.ok(userService.changeSystemRole(userDetails.getUser(), id, request));
    }

    @GetMapping("/{id}/skills")
    public ResponseEntity<List<UserSkillResponse>> getUserSkills(@PathVariable Long id) {
        return ResponseEntity.ok(userSkillService.getUserSkills(id));
    }

    @GetMapping("/me/roles")
    public ResponseEntity<UserRolesResponse> getMyRoles(@AuthenticationPrincipal CustomUserDetails userDetails) {
        return ResponseEntity.ok(userService.getRoles(userDetails.getUser().getId()));
    }

    @PutMapping("/me/roles")
    public ResponseEntity<UserRolesResponse> updateMyRoles(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @Valid @RequestBody UpdateMyRolesRequest request) {
        return ResponseEntity.ok(userService.updateMyRoles(userDetails.getUser(), request));
    }

    @GetMapping("/{id}/roles")
    public ResponseEntity<UserRolesResponse> getUserRoles(@PathVariable Long id) {
        return ResponseEntity.ok(userService.getRoles(id));
    }
}