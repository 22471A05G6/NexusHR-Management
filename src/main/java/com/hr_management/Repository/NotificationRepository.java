package com.hr_management.Repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hr_management.Entity.PortalNotification;

public interface NotificationRepository extends JpaRepository<PortalNotification, Long> {

    List<PortalNotification> findTop50ByRecipientEmailIgnoreCaseOrderByCreatedAtDesc(String recipientEmail);

    Optional<PortalNotification> findByIdAndRecipientEmailIgnoreCase(Long id, String recipientEmail);
}
