package com.growtogether.service;

import com.growtogether.dto.MessageDtos.*;
import com.growtogether.entity.*;
import com.growtogether.exception.BadRequestException;
import com.growtogether.exception.ResourceNotFoundException;
import com.growtogether.repository.MessageRepository;
import com.growtogether.repository.UserProfileRepository;
import com.growtogether.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class MessageService {

    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final NotificationService notificationService;

    public MessageService(
        MessageRepository messageRepository,
        UserRepository userRepository,
        UserProfileRepository userProfileRepository,
        NotificationService notificationService
    ) {
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public MessageDto sendMessage(Long senderId, SendMessageRequest request) {
        if (senderId.equals(request.receiverId())) {
            throw new BadRequestException("You cannot send a direct message to yourself.");
        }
        User sender = userRepository.findById(senderId)
            .orElseThrow(() -> new ResourceNotFoundException("Sender not found."));
        User receiver = userRepository.findById(request.receiverId())
            .orElseThrow(() -> new ResourceNotFoundException("Recipient user not found."));

        Message msg = new Message();
        msg.setSender(sender);
        msg.setReceiver(receiver);
        msg.setContent(request.content().trim());
        msg.setRead(false);
        msg = messageRepository.save(msg);

        notificationService.notify(
            receiver,
            sender,
            NotificationType.MESSAGE,
            "New Message",
            "@" + sender.getUsername() + " sent you a message.",
            msg.getId()
        );

        return toDto(msg, senderId);
    }

    @Transactional
    public List<MessageDto> getConversation(Long currentUserId, Long partnerId) {
        userRepository.findById(partnerId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        messageRepository.markConversationAsRead(currentUserId, partnerId, LocalDateTime.now());
        return messageRepository.findConversation(currentUserId, partnerId).stream()
            .map(m -> toDto(m, currentUserId))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<ConversationDto> getConversations(Long currentUserId) {
        List<Message> allMessages = messageRepository.findAllForUserOrderByCreatedAtDesc(currentUserId);
        Map<Long, Message> latestByPartner = new LinkedHashMap<>();

        for (Message m : allMessages) {
            Long partnerId = m.getSender().getId().equals(currentUserId)
                ? m.getReceiver().getId()
                : m.getSender().getId();
            latestByPartner.putIfAbsent(partnerId, m);
        }

        List<ConversationDto> result = new ArrayList<>();
        for (Map.Entry<Long, Message> entry : latestByPartner.entrySet()) {
            Long partnerId = entry.getKey();
            Message latest = entry.getValue();
            User partner = latest.getSender().getId().equals(currentUserId) ? latest.getReceiver() : latest.getSender();
            UserProfile p = userProfileRepository.findByUserId(partnerId).orElse(null);
            long unread = messageRepository.countBySenderIdAndReceiverIdAndReadFalse(partnerId, currentUserId);

            result.add(new ConversationDto(
                partner.getId(),
                partner.getUsername(),
                p != null ? p.getFullName() : partner.getUsername(),
                p != null ? p.getHeadline() : "",
                p != null ? p.getAvatarUrl() : null,
                latest.getContent(),
                latest.getCreatedAt(),
                unread
            ));
        }
        return result;
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long currentUserId) {
        return messageRepository.countByReceiverIdAndReadFalse(currentUserId);
    }

    private MessageDto toDto(Message m, Long currentUserId) {
        User sender = m.getSender();
        User receiver = m.getReceiver();
        UserProfile sp = userProfileRepository.findByUserId(sender.getId()).orElse(null);
        UserProfile rp = userProfileRepository.findByUserId(receiver.getId()).orElse(null);

        return new MessageDto(
            m.getId(),
            sender.getId(),
            sender.getUsername(),
            sp != null ? sp.getFullName() : sender.getUsername(),
            sp != null ? sp.getAvatarUrl() : null,
            receiver.getId(),
            receiver.getUsername(),
            rp != null ? rp.getFullName() : receiver.getUsername(),
            m.getContent(),
            m.isRead(),
            m.getReadAt(),
            m.getCreatedAt(),
            sender.getId().equals(currentUserId)
        );
    }
}
