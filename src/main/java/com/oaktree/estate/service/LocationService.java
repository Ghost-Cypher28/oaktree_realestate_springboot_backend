package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.City;
import com.oaktree.estate.domain.Country;
import com.oaktree.estate.domain.State;
import com.oaktree.estate.dto.CityDto;
import com.oaktree.estate.dto.LocationTreeDto;
import com.oaktree.estate.repository.CityRepository;
import com.oaktree.estate.repository.CountryRepository;
import com.oaktree.estate.repository.PropertyRepository;
import com.oaktree.estate.repository.StateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class LocationService {

    private final CityRepository cityRepository;
    private final StateRepository stateRepository;
    private final CountryRepository countryRepository;
    private final PropertyRepository propertyRepository;
    private final DtoMapper mapper;

    public LocationService(CityRepository cityRepository,
                           StateRepository stateRepository,
                           CountryRepository countryRepository,
                           PropertyRepository propertyRepository,
                           DtoMapper mapper) {
        this.cityRepository = cityRepository;
        this.stateRepository = stateRepository;
        this.countryRepository = countryRepository;
        this.propertyRepository = propertyRepository;
        this.mapper = mapper;
    }

    private CityDto toDto(City city) {
        long count = propertyRepository.countByCityIdAndPublishedTrueAndModeration(city.getId(), "approved");
        return mapper.city(city, count);
    }

    @Transactional(readOnly = true)
    public List<CityDto> cities(String keyword) {
        List<City> cities = (keyword == null || keyword.isBlank())
                ? cityRepository.findAllWithLocation()
                : cityRepository.search(keyword.trim());
        return cities.stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CityDto> featuredCities() {
        return cityRepository.findFeatured().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CityDto> citiesByState(Long stateId) {
        return cityRepository.findByStateIdOrderByNameAsc(stateId).stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public CityDto cityBySlug(String slug) {
        City city = cityRepository.findBySlug(slug)
                .orElseThrow(() -> ApiException.notFound("City not found."));
        return toDto(city);
    }

    @Transactional(readOnly = true)
    public LocationTreeDto tree() {
        List<Country> countries = countryRepository.findAll().stream()
                .sorted(Comparator.comparing(Country::getName))
                .toList();
        List<State> states = stateRepository.findAll().stream()
                .sorted(Comparator.comparing(State::getName))
                .toList();
        List<City> cities = cityRepository.findAllWithLocation();
        Map<Long, List<City>> citiesByState = cities.stream()
                .filter(city -> city.getState() != null)
                .collect(Collectors.groupingBy(city -> city.getState().getId()));

        List<LocationTreeDto.CountryNode> countryNodes = countries.stream().map(country -> {
            List<LocationTreeDto.StateNode> stateNodes = states.stream()
                    .filter(state -> state.getCountry() != null && state.getCountry().getId().equals(country.getId()))
                    .map(state -> {
                        List<LocationTreeDto.CityNode> cityNodes = citiesByState
                                .getOrDefault(state.getId(), List.of()).stream()
                                .map(city -> new LocationTreeDto.CityNode(city.getId(), city.getName(), city.getSlug(),
                                        state.getName(), state.getAbbreviation()))
                                .toList();
                        return new LocationTreeDto.StateNode(state.getId(), state.getName(), state.getAbbreviation(), cityNodes);
                    })
                    .toList();
            return new LocationTreeDto.CountryNode(country.getId(), country.getName(), country.getCode(), stateNodes);
        }).toList();
        return new LocationTreeDto(countryNodes);
    }
}
