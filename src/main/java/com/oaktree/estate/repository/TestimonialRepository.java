package com.oaktree.estate.repository;

import com.oaktree.estate.domain.Testimonial;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TestimonialRepository extends JpaRepository<Testimonial, Long> {
    List<Testimonial> findAllByOrderBySortOrderAsc();
}
