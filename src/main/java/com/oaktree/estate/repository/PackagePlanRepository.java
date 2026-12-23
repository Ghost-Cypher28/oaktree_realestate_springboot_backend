package com.oaktree.estate.repository;

import com.oaktree.estate.domain.PackagePlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PackagePlanRepository extends JpaRepository<PackagePlan, Long> {
    List<PackagePlan> findAllByOrderBySortOrderAsc();

    Optional<PackagePlan> findFirstByDefaultPackageTrue();
}
