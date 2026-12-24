package com.oaktree.estate.repository;

import com.oaktree.estate.domain.State;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StateRepository extends JpaRepository<State, Long> {
    List<State> findByCountryIdOrderByNameAsc(Long countryId);

    @EntityGraph(attributePaths = {"country"})
    List<State> findAllByOrderByNameAsc();

    Optional<State> findByAbbreviation(String abbreviation);

    long countByCountryId(Long countryId);

    boolean existsByNameIgnoreCaseAndCountryId(String name, Long countryId);

    boolean existsByNameIgnoreCaseAndCountryIdAndIdNot(String name, Long countryId, Long id);
}
