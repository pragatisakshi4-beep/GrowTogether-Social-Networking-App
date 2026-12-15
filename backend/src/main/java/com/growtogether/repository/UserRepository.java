package com.growtogether.repository;

import com.growtogether.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    Optional<User> findByUsernameIgnoreCase(String username);
    Optional<User> findByEmailIgnoreCaseOrUsernameIgnoreCase(String email, String username);
    Optional<User> findByResetToken(String resetToken);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);

    @Query("""
        SELECT u FROM User u
        LEFT JOIN u.profile p
        WHERE u.enabled = true AND (
            LOWER(u.username) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(p.fullName, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(p.skills, '')) LIKE LOWER(CONCAT('%', :q, '%'))
            OR LOWER(COALESCE(p.interests, '')) LIKE LOWER(CONCAT('%', :q, '%'))
        )
        """)
    Page<User> searchUsers(@Param("q") String query, Pageable pageable);
}
