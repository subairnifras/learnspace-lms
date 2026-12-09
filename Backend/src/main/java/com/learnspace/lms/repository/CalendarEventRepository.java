package com.learnspace.lms.repository;

import com.learnspace.lms.entity.CalendarEvent;
import com.learnspace.lms.enums.CalendarEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface CalendarEventRepository
        extends JpaRepository<CalendarEvent, Long> {

    Optional<CalendarEvent> findByIdAndUser_Id(
            Long id,
            Long userId
    );

    List<CalendarEvent> findAllByUser_IdOrderByStartAtAsc(
            Long userId
    );

    List<CalendarEvent> findAllByUser_IdAndEventTypeOrderByStartAtAsc(
            Long userId,
            CalendarEventType eventType
    );

    List<CalendarEvent> findAllByUser_IdAndStartAtGreaterThanEqualOrderByStartAtAsc(
            Long userId,
            Instant startAt
    );

    List<CalendarEvent> findAllByUser_IdAndStartAtGreaterThanEqualAndStartAtLessThanOrderByStartAtAsc(
            Long userId,
            Instant rangeStart,
            Instant rangeEnd
    );

    long countByUser_Id(Long userId);

    long countByUser_IdAndEventType(
            Long userId,
            CalendarEventType eventType
    );
}