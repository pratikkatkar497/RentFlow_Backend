
package com.RentFlow.repository;

import java.time.LocalDateTime;
import java.util.List;

import javax.persistence.LockModeType;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.RentFlow.entity.NotificationOutbox;
import com.RentFlow.enums.NotificationOutboxStatus;

public interface NotificationOutboxRepository
        extends JpaRepository<NotificationOutbox, Long> {

  

    List<NotificationOutbox>
    findByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
            NotificationOutboxStatus status,
            LocalDateTime now,
            Pageable pageable);
    
    boolean existsByEventKey(String eventKey);

    @Query("SELECT o.id FROM NotificationOutbox o "
         + "WHERE o.status = :status "
         + "AND o.nextAttemptAt <= :now "
         + "ORDER BY o.createdAt ASC")
    List<Long> findDueEventIds(
            @Param("status") NotificationOutboxStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM NotificationOutbox o WHERE o.id = :id")
    java.util.Optional<NotificationOutbox> findByIdForUpdate(
            @Param("id") Long id);
    
}
