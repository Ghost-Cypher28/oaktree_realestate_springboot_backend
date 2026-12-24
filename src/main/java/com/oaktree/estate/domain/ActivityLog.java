package com.oaktree.estate.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "activity_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ActivityLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long actorId;

    private String actorName;

    @Column(nullable = false)
    private String action;

    @Column(length = 1000)
    private String description;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
