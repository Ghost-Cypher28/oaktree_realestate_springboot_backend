package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Consultation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConsultationRepository extends JpaRepository<Consultation, Long> {
    void deleteByPropertyId(Long propertyId);
}
