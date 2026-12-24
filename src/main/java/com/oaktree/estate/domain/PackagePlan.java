package com.oaktree.estate.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "packages")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackagePlan extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(precision = 12, scale = 2)
    private BigDecimal price;

    @Builder.Default
    private String currency = "USD";

    @Builder.Default
    private int credits = 1;

    private Integer discount;
    private Integer durationDays;

    @Builder.Default
    private boolean defaultPackage = false;

    @Builder.Default
    private boolean featured = false;

    private int sortOrder;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "package_features", joinColumns = @JoinColumn(name = "package_id"))
    @OrderColumn(name = "sort_order")
    @Column(name = "feature", length = 500)
    @Builder.Default
    private List<String> features = new ArrayList<>();
}
