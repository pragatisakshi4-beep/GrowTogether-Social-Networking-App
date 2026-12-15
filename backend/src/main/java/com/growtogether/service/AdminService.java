package com.growtogether.service;

import com.growtogether.dto.AdminDtos.*;
import com.growtogether.entity.*;
import com.growtogether.exception.BadRequestException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final PostRepository postRepository;
    private final GoalRepository goalRepository;
    private final ReportRepository reportRepository;
    private final MessageRepository messageRepository;

    public AdminService(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        PostRepository postRepository,
        GoalRepository goalRepository,
        ReportRepository reportRepository,
        MessageRepository messageRepository
    ) {
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.postRepository = postRepository;
        this.goalRepository = goalRepository;
        this.reportRepository = reportRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboard() {
        AdminStatsDto stats = new AdminStatsDto(
            userRepository.count(),
            userRepository.findAll().stream().filter(User::isEnabled).count(),
            postRepository.countByRemovedFalse(),
            goalRepository.count(),
            goalRepository.countByStatus(GoalStatus.COMPLETED),
            reportRepository.countByStatus(ReportStatus.PENDING),
            messageRepository.count()
        );

        List<PlatformActivityDto> activity = new ArrayList<>();
        userRepository.findAll(PageRequest.of(0, 5, Sort.by(Sort.Direction.DESC, "createdAt"))).forEach(u ->
            activity.add(new PlatformActivityDto("USER_JOINED", "New user registered: @" + u.getUsername(), u.getUsername(), u.getCreatedAt()))
        );
        postRepository.findByRemovedFalseOrderByCreatedAtDesc(PageRequest.of(0, 5)).forEach(p ->
            activity.add(new PlatformActivityDto("POST_CREATED", "Post published in " + p.getCategory(), p.getAuthor().getUsername(), p.getCreatedAt()))
        );
        reportRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(0, 5)).forEach(r ->
            activity.add(new PlatformActivityDto("POST_REPORTED", "Post #" + r.getPost().getId() + " reported (" + r.getReason() + ")", r.getReporter().getUsername(), r.getCreatedAt()))
        );

        activity.sort(Comparator.comparing(PlatformActivityDto::timestamp).reversed());
        return new AdminDashboardDto(stats, activity.stream().limit(12).toList());
    }

    @Transactional(readOnly = true)
    public Page<AdminUserDto> getUsers(int page, int size) {
        return userRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")))
            .map(u -> {
                UserProfile p = userProfileRepository.findByUserId(u.getId()).orElse(null);
                return new AdminUserDto(
                    u.getId(),
                    u.getUsername(),
                    u.getEmail(),
                    p != null ? p.getFullName() : u.getUsername(),
                    u.getRole(),
                    u.isEnabled(),
                    u.isLocked(),
                    p != null ? p.getPoints() : 0,
                    p != null ? p.getCurrentStreak() : 0,
                    u.getCreatedAt()
                );
            });
    }

    @Transactional
    public AdminUserDto updateUserStatus(Long targetUserId, Long adminId, UpdateUserStatusRequest request) {
        User target = userRepository.findById(targetUserId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (target.getId().equals(adminId) && Boolean.FALSE.equals(request.enabled())) {
            throw new BadRequestException("Administrators cannot disable their own active account.");
        }

        if (request.enabled() != null) {
            target.setEnabled(request.enabled());
        }
        if (request.locked() != null) {
            target.setLocked(request.locked());
        }
        if (request.role() != null) {
            target.setRole(request.role());
        }
        target = userRepository.save(target);
        UserProfile p = userProfileRepository.findByUserId(target.getId()).orElse(null);
        return new AdminUserDto(
            target.getId(),
            target.getUsername(),
            target.getEmail(),
            p != null ? p.getFullName() : target.getUsername(),
            target.getRole(),
            target.isEnabled(),
            target.isLocked(),
            p != null ? p.getPoints() : 0,
            p != null ? p.getCurrentStreak() : 0,
            target.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public Page<ReportDto> getReports(String status, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size);
        Page<Report> reports = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status))
            ? reportRepository.findByStatusOrderByCreatedAtDesc(ReportStatus.valueOf(status.toUpperCase()), pageable)
            : reportRepository.findAllByOrderByCreatedAtDesc(pageable);

        return reports.map(this::toReportDto);
    }

    @Transactional
    public ReportDto resolveReport(Long reportId, Long adminId, ResolveReportRequest request) {
        Report report = reportRepository.findById(reportId)
            .orElseThrow(() -> new ResourceNotFoundException("Report not found."));
        User admin = userRepository.findById(adminId)
            .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));

        String action = request.action().trim().toUpperCase();
        if ("REMOVE_POST".equals(action)) {
            Post post = report.getPost();
            post.setRemoved(true);
            postRepository.save(post);
            report.setStatus(ReportStatus.RESOLVED_REMOVED);
        } else if ("DISMISS".equals(action)) {
            report.setStatus(ReportStatus.DISMISSED);
        } else {
            throw new BadRequestException("Invalid moderation action. Use REMOVE_POST or DISMISS.");
        }

        report.setReviewedBy(admin);
        report.setReviewedAt(LocalDateTime.now());
        return toReportDto(reportRepository.save(report));
    }

    private ReportDto toReportDto(Report r) {
        Post p = r.getPost();
        return new ReportDto(
            r.getId(),
            p.getId(),
            p.getContent(),
            p.getAuthor().getUsername(),
            p.isRemoved(),
            r.getReporter().getUsername(),
            r.getReason(),
            r.getDetails(),
            r.getStatus(),
            r.getReviewedBy() != null ? r.getReviewedBy().getUsername() : null,
            r.getReviewedAt(),
            r.getCreatedAt()
        );
    }
}
