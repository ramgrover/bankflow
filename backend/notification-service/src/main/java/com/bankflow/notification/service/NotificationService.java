package com.bankflow.notification.service;

import com.bankflow.notification.dto.NotificationResponse;
import com.bankflow.notification.entity.Notification;
import com.bankflow.notification.repository.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void createTransferSent(Long userId, String reference, BigDecimal amount,
                                   String toAccount, String recipientName) {
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .type("TRANSFER_SENT")
                .title("Transfer sent")
                .message("You sent $%s to %s (%s)".formatted(amount, recipientName, toAccount))
                .reference(reference)
                .seen(false)
                .build());
    }

    @Transactional
    public void createTransferReceived(Long userId, String reference, BigDecimal amount,
                                       String fromAccount, String senderName) {
        notificationRepository.save(Notification.builder()
                .userId(userId)
                .type("TRANSFER_RECEIVED")
                .title("Money received")
                .message("%s sent you $%s (from %s)".formatted(senderName, amount, fromAccount))
                .reference(reference)
                .seen(false)
                .build());
    }

    @Transactional(readOnly = true)
    public List<NotificationResponse> forUser(Long userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(NotificationResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public long unseenCount(Long userId) {
        return notificationRepository.countByUserIdAndSeenFalse(userId);
    }

    @Transactional
    public void markAllSeen(Long userId) {
        List<Notification> notifications =
                notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
        notifications.forEach(n -> n.setSeen(true));
        notificationRepository.saveAll(notifications);
    }
}
