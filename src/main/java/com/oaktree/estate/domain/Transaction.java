package com.oaktree.estate.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "account_transactions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id")
    private Account account;

    private String packageName;

    @Column(precision = 12, scale = 2)
    private BigDecimal amount;

    private int credits;

    @Builder.Default
    private String status = "completed";

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
