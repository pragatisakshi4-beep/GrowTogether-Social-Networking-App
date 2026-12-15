package com.growtogether.controller;

import com.growtogether.dto.AdminDtos.*;
import com.growtogether.security.CustomUserDetails;
import com.growtogether.service.AdminService;
import com.growtogether.service.PostService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;
    private final PostService postService;

    public AdminController(AdminService adminService, PostService postService) {
        this.adminService = adminService;
        this.postService = postService;
    }

    @GetMapping("/dashboard")
    public ResponseEntity<AdminDashboardDto> dashboard() {
        return ResponseEntity.ok(adminService.getDashboard());
    }

    @GetMapping("/users")
    public ResponseEntity<Page<AdminUserDto>> users(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(adminService.getUsers(page, size));
    }

    @PatchMapping("/users/{userId}")
    public ResponseEntity<AdminUserDto> updateUserStatus(
        @AuthenticationPrincipal CustomUserDetails admin,
        @PathVariable Long userId,
        @RequestBody UpdateUserStatusRequest request
    ) {
        return ResponseEntity.ok(adminService.updateUserStatus(userId, admin.getId(), request));
    }

    @GetMapping("/reports")
    public ResponseEntity<Page<ReportDto>> reports(
        @RequestParam(defaultValue = "ALL") String status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(adminService.getReports(status, page, size));
    }

    @PostMapping("/reports/{reportId}/resolve")
    public ResponseEntity<ReportDto> resolveReport(
        @AuthenticationPrincipal CustomUserDetails admin,
        @PathVariable Long reportId,
        @Valid @RequestBody ResolveReportRequest request
    ) {
        return ResponseEntity.ok(adminService.resolveReport(reportId, admin.getId(), request));
    }

    @DeleteMapping("/posts/{postId}")
    public ResponseEntity<Map<String, String>> removePost(
        @AuthenticationPrincipal CustomUserDetails admin,
        @PathVariable Long postId
    ) {
        postService.deletePost(admin.getId(), postId, true);
        return ResponseEntity.ok(Map.of("message", "Post removed by administrator."));
    }
}
