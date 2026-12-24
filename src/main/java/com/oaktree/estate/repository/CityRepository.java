package com.oaktree.estate.repository;

import com.oaktree.estate.domain.City;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface CityRepository extends JpaRepository<City, Long> {

    Optional<City> findBySlug(String slug);

    @EntityGraph(attributePaths = {"state", "country"})
    @Query("select c from City c order by c.name asc")
    List<City> findAllWithLocation();

    @EntityGraph(attributePaths = {"state", "country"})
    @Query("select c from City c where c.featured = true order by c.id asc")
    List<City> findFeatured();

    @EntityGraph(attributePaths = {"state", "country"})
    List<City> findByStateIdOrderByNameAsc(Long stateId);

    @Query("select c from City c where lower(c.name) like lower(concat('%', :q, '%')) order by c.name asc")
    List<City> search(@Param("q") String query);

    long countByStateId(Long stateId);

    long countByCountryId(Long countryId);

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsByNameIgnoreCaseAndStateId(String name, Long stateId);

    boolean existsByNameIgnoreCaseAndStateIdAndIdNot(String name, Long stateId, Long id);
}
