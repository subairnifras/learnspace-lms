package com.learnspace.lms.entity;

import com.learnspace.lms.enums.CalendarEventType;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "calendar_events")
public class CalendarEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
            name = "user_id",
            nullable = false,
            updatable = false
    )
    private User user;

    @Column(name = "title", nullable = false, length = 255)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private CalendarEventType eventType =
            CalendarEventType.PERSONAL;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at")
    private Instant endAt;

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false
    )
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected CalendarEvent() {
    }

    public CalendarEvent(
            User user,
            String title,
            Instant startAt,
            Instant endAt
    ) {

        this.user = Objects.requireNonNull(
                user, "User is required"
        );

        setTitle(title);
        updateSchedule(startAt, endAt);
    }

    @PrePersist
    protected void onCreate() {

        Instant now = Instant.now();

        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt = Instant.now();
    }

    public void updateSchedule(
            Instant startAt,
            Instant endAt
    ) {

        Objects.requireNonNull(
                startAt, "Start date is required"
        );

        if (endAt != null && endAt.isBefore(startAt)) {

            throw new IllegalArgumentException(
                    "End date cannot precede start date"
            );
        }

        this.startAt = startAt;
        this.endAt = endAt;
    }

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {

        if (title == null || title.isBlank()) {

            throw new IllegalArgumentException(
                    "Event title is required"
            );
        }

        if (title.trim().length() > 255) {

            throw new IllegalArgumentException(
                    "Event title cannot exceed 255 characters"
            );
        }

        this.title = title.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CalendarEventType getEventType() {
        return eventType;
    }

    public void setEventType(CalendarEventType eventType) {

        this.eventType = Objects.requireNonNull(
                eventType, "Event type is required"
        );
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}