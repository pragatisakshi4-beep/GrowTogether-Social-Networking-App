package com.growtogether.config;

import com.growtogether.entity.*;
import com.growtogether.repository.*;
import com.growtogether.service.BadgeService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedGrowTogetherData(
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        PostRepository postRepository,
        CommentRepository commentRepository,
        FollowRepository followRepository,
        GoalRepository goalRepository,
        GoalProgressRepository goalProgressRepository,
        MessageRepository messageRepository,
        NotificationRepository notificationRepository,
        ReportRepository reportRepository,
        BadgeService badgeService,
        PasswordEncoder passwordEncoder
    ) {
        return args -> {
            badgeService.ensureDefaultBadgesExist();
            if (userRepository.count() > 0) {
                return;
            }

            User admin = createUser(userRepository, userProfileRepository, passwordEncoder,
                "admin", "admin@growtogether.app", "Admin@123", Role.ADMIN,
                "Aarav Mehta", "Platform Mentor & Community Lead",
                "Helping learners stay accountable and fostering a positive growth community.",
                "Bengaluru, India", "Leadership, Java, System Design, Mentoring",
                "EdTech, Community Building, AI Productivity", 5, 12, 420);

            User priya = createUser(userRepository, userProfileRepository, passwordEncoder,
                "priya_dev", "priya@growtogether.app", "User@123", Role.USER,
                "Priya Sharma", "Full-Stack Developer | Spring Boot & React",
                "Building scalable web apps, documenting daily coding streaks, and learning applied AI.",
                "Pune, India", "Java 21, Spring Boot, React, MySQL, Tailwind CSS",
                "Web Architecture, Clean Code, AI Assistants", 4, 9, 310);

            User rohan = createUser(userRepository, userProfileRepository, passwordEncoder,
                "rohan_ai", "rohan@growtogether.app", "User@123", Role.USER,
                "Rohan Verma", "Data & ML Explorer",
                "Practicing Python, data engineering, and daily focus habits with the GrowTogether crew.",
                "Delhi, India", "Python, SQL, Machine Learning, Data Visualization",
                "Applied AI, Habit Design, Public Speaking", 2, 6, 190);

            User maya = createUser(userRepository, userProfileRepository, passwordEncoder,
                "maya_ux", "maya@growtogether.app", "User@123", Role.USER,
                "Maya Kapoor", "Product Designer & Frontend Builder",
                "Designing accessible, calm productivity tools and learning React state patterns.",
                "Mumbai, India", "UI/UX Design, React, CSS Architecture, Accessibility",
                "Design Systems, Mindfulness, Creative Coding", 3, 7, 230);

            // Follows
            createFollow(followRepository, userProfileRepository, priya, admin);
            createFollow(followRepository, userProfileRepository, priya, rohan);
            createFollow(followRepository, userProfileRepository, rohan, priya);
            createFollow(followRepository, userProfileRepository, maya, priya);
            createFollow(followRepository, userProfileRepository, admin, priya);

            // Posts
            Post p1 = createPost(postRepository, priya,
                "Just wrapped up my 4th consecutive day practicing Spring Security + JWT stateless auth! Breaking big backend topics into 30-minute daily milestones makes everything click.",
                "Engineering", "SpringBoot,Java21,JWT,LearningInPublic");
            p1.setLikesCount(2);
            p1.setCommentsCount(1);
            postRepository.save(p1);

            Post p2 = createPost(postRepository, rohan,
                "Tip for anyone building consistent study habits: track measurable daily output (e.g., 2 solved problems or 1 documented API endpoint) instead of vague hours.",
                "Productivity", "Habits,DailyStreak,GrowthMindset");
            p2.setLikesCount(1);
            postRepository.save(p2);

            Post p3 = createPost(postRepository, maya,
                "Redesigned my weekly study planner card with cleaner spacing and higher contrast. Small UI improvements make returning to your goals every morning a joy!",
                "Design", "UIUX,Frontend,DesignSystems");
            postRepository.save(p3);

            Post p4 = createPost(postRepository, admin,
                "Welcome to GrowTogether! Set your first 30-day goal in the Goals Dashboard, try Grow AI for a personalized learning plan, and encourage a fellow learner today.",
                "Community", "GrowTogether,Welcome,Accountability");
            postRepository.save(p4);

            // Comments
            Comment c1 = new Comment();
            c1.setPost(p1);
            c1.setAuthor(admin);
            c1.setContent("Great consistency, Priya! Stateless JWT with clean DTO validation is a rock-solid foundation.");
            commentRepository.save(c1);

            // Goals & Progress
            Goal g1 = new Goal();
            g1.setUser(priya);
            g1.setTitle("Master Spring Boot & React Full-Stack Architecture");
            g1.setDescription("Build and test a complete production-style full-stack project with clean REST APIs and MySQL.");
            g1.setCategory("Engineering");
            g1.setTargetValue(10);
            g1.setCurrentValue(7);
            g1.setUnit("modules");
            g1.setProgressPercent(70);
            g1.setStatus(GoalStatus.ACTIVE);
            g1.setDeadline(LocalDate.now().plusDays(10));
            g1.setStreakCount(4);
            g1.setLastActivityDate(LocalDate.now());
            g1 = goalRepository.save(g1);

            Goal g2 = new Goal();
            g2.setUser(priya);
            g2.setTitle("Read 12 Technical & Growth Articles");
            g2.setDescription("Summarize key takeaways in the GrowTogether feed after each article.");
            g2.setCategory("Reading");
            g2.setTargetValue(12);
            g2.setCurrentValue(12);
            g2.setUnit("articles");
            g2.setProgressPercent(100);
            g2.setStatus(GoalStatus.COMPLETED);
            g2.setDeadline(LocalDate.now().minusDays(1));
            g2.setStreakCount(5);
            g2.setLastActivityDate(LocalDate.now().minusDays(1));
            goalRepository.save(g2);

            for (int d = 3; d >= 0; d--) {
                GoalProgress gp = new GoalProgress();
                gp.setGoal(g1);
                gp.setUser(priya);
                gp.setProgressDelta(1);
                gp.setProgressAfter(Math.min(100, 40 + (3 - d) * 10));
                gp.setActivityNote("Completed milestone session #" + (4 - d) + " with unit tests.");
                gp.setLoggedDate(LocalDate.now().minusDays(d));
                goalProgressRepository.save(gp);
            }

            // Messages
            Message m1 = new Message();
            m1.setSender(rohan);
            m1.setReceiver(priya);
            m1.setContent("Hey Priya! Loved your post on JWT auth. Are you also adding a Python AI microservice?");
            m1.setRead(false);
            messageRepository.save(m1);

            Message m2 = new Message();
            m2.setSender(admin);
            m2.setReceiver(priya);
            m2.setContent("Welcome aboard! Let me know if you need feedback on your 30-day roadmap.");
            m2.setRead(true);
            messageRepository.save(m2);

            // Notifications
            Notification n1 = new Notification();
            n1.setUser(priya);
            n1.setActor(admin);
            n1.setType(NotificationType.COMMENT);
            n1.setTitle("New Comment");
            n1.setMessage("@admin commented on your post about Spring Security + JWT.");
            n1.setReferenceId(p1.getId());
            notificationRepository.save(n1);

            Notification n2 = new Notification();
            n2.setUser(priya);
            n2.setType(NotificationType.GOAL_REMINDER);
            n2.setTitle("Keep Your Streak Alive");
            n2.setMessage("You're at 70% on \"Master Spring Boot & React Full-Stack Architecture\" — log today's progress!");
            n2.setReferenceId(g1.getId());
            notificationRepository.save(n2);

            // Sample pending report for Admin Dashboard testing
            Report r1 = new Report();
            r1.setReporter(rohan);
            r1.setPost(p3);
            r1.setReason("Demo Moderation Check");
            r1.setDetails("Sample flagged item so administrators can test Dismiss or Remove Post actions.");
            r1.setStatus(ReportStatus.PENDING);
            reportRepository.save(r1);

            badgeService.evaluateAndAwardBadges(priya);
            badgeService.evaluateAndAwardBadges(admin);
        };
    }

    private User createUser(
        UserRepository userRepo,
        UserProfileRepository profileRepo,
        PasswordEncoder encoder,
        String username,
        String email,
        String rawPassword,
        Role role,
        String fullName,
        String headline,
        String bio,
        String location,
        String skills,
        String interests,
        int currentStreak,
        int longestStreak,
        int points
    ) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(rawPassword));
        u.setRole(role);
        u.setEnabled(true);
        u.setLocked(false);
        u = userRepo.save(u);

        UserProfile p = new UserProfile();
        p.setUser(u);
        p.setFullName(fullName);
        p.setHeadline(headline);
        p.setBio(bio);
        p.setLocation(location);
        p.setSkills(skills);
        p.setInterests(interests);
        p.setCurrentStreak(currentStreak);
        p.setLongestStreak(longestStreak);
        p.setPoints(points);
        p = profileRepo.save(p);
        u.setProfile(p);
        return u;
    }

    private void createFollow(
        FollowRepository followRepo,
        UserProfileRepository profileRepo,
        User follower,
        User following
    ) {
        Follow f = new Follow();
        f.setFollower(follower);
        f.setFollowing(following);
        followRepo.save(f);

        UserProfile fp = profileRepo.findByUserId(follower.getId()).orElseThrow();
        fp.setFollowingCount(fp.getFollowingCount() + 1);
        profileRepo.save(fp);

        UserProfile tp = profileRepo.findByUserId(following.getId()).orElseThrow();
        tp.setFollowersCount(tp.getFollowersCount() + 1);
        profileRepo.save(tp);
    }

    private Post createPost(PostRepository postRepo, User author, String content, String category, String tags) {
        Post p = new Post();
        p.setAuthor(author);
        p.setContent(content);
        p.setCategory(category);
        p.setTags(tags);
        return postRepo.save(p);
    }
}
