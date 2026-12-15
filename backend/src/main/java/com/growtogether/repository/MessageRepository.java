package com.growtogether.repository;

import com.growtogether.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
        SELECT m FROM Message m
        WHERE (m.sender.id = :userA AND m.receiver.id = :userB)
           OR (m.sender.id = :userB AND m.receiver.id = :userA)
        ORDER BY m.createdAt ASC
        """)
    List<Message> findConversation(@Param("userA") Long userA, @Param("userB") Long userB);

    @Query("""
        SELECT m FROM Message m
        WHERE m.sender.id = :userId OR m.receiver.id = :userId
        ORDER BY m.createdAt DESC
        """)
    List<Message> findAllForUserOrderByCreatedAtDesc(@Param("userId") Long userId);

    long countByReceiverIdAndReadFalse(Long receiverId);

    long countBySenderIdAndReceiverIdAndReadFalse(Long senderId, Long receiverId);

    @Modifying
    @Query("""
        UPDATE Message m
        SET m.read = true, m.readAt = :readAt
        WHERE m.sender.id = :partnerId AND m.receiver.id = :currentUserId AND m.read = false
        """)
    int markConversationAsRead(@Param("currentUserId") Long currentUserId,
                               @Param("partnerId") Long partnerId,
                               @Param("readAt") LocalDateTime readAt);
}
