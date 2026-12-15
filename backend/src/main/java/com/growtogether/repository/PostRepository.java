package com.growtogether.repository;

import com.growtogether.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface PostRepository extends JpaRepository<Post, Long> {

    Page<Post> findByRemovedFalseOrderByCreatedAtDesc(Pageable pageable);

    Page<Post> findByAuthorIdAndRemovedFalseOrderByCreatedAtDesc(Long authorId, Pageable pageable);

    @Query("""
        SELECT p FROM Post p
        WHERE p.removed = false
          AND (p.author.id IN :authorIds OR p.author.id = :currentUserId)
        ORDER BY p.createdAt DESC
        """)
    Page<Post> findFeedPosts(@Param("currentUserId") Long currentUserId,
                             @Param("authorIds") Collection<Long> authorIds,
                             Pageable pageable);

    @Query("""
        SELECT p FROM Post p
        WHERE p.removed = false
          AND (
              LOWER(p.content) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(COALESCE(p.category, '')) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(COALESCE(p.tags, '')) LIKE LOWER(CONCAT('%', :q, '%'))
              OR LOWER(p.author.username) LIKE LOWER(CONCAT('%', :q, '%'))
          )
        ORDER BY p.createdAt DESC
        """)
    Page<Post> searchPosts(@Param("q") String query, Pageable pageable);

    Page<Post> findByRemovedFalseAndCategoryIgnoreCaseOrderByCreatedAtDesc(String category, Pageable pageable);

    long countByAuthorIdAndRemovedFalse(Long authorId);

    long countByRemovedFalse();
}
