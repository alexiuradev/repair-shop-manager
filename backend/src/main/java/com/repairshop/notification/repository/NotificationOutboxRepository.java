package com.repairshop.notification.repository;

import com.repairshop.notification.domain.NotificationOutboxMessage;
import com.repairshop.notification.domain.NotificationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutboxMessage, Long> {

    boolean existsByEventKey(String eventKey);

    List<NotificationOutboxMessage> findTop20ByStatusInAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            Collection<NotificationStatus> statuses,
            Instant nextAttemptAt);

    Page<NotificationOutboxMessage> findAllByStatus(
            NotificationStatus status,
            Pageable pageable);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update NotificationOutboxMessage message
            set message.status = :processing,
                message.attempts = message.attempts + 1,
                message.nextAttemptAt = :leaseUntil
            where message.id = :id
                and (
                    (message.status = :pending and message.nextAttemptAt <= :now)
                    or (message.status = :processing and message.nextAttemptAt <= :now)
                )
            """)
    int claim(
            @Param("id") Long id,
            @Param("pending") NotificationStatus pending,
            @Param("processing") NotificationStatus processing,
            @Param("now") Instant now,
            @Param("leaseUntil") Instant leaseUntil);
}
