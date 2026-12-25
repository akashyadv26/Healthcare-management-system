package com.openhcms.notification.repository;

import com.openhcms.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findAllByOrganizationIdOrderByCreatedAtDesc(Long orgId);
}
