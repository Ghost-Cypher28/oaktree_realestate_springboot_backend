package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.common.AuditContext;
import com.oaktree.estate.common.SlugUtils;
import com.oaktree.estate.domain.City;
import com.oaktree.estate.domain.Country;
import com.oaktree.estate.domain.State;
import com.oaktree.estate.dto.CityAdminDto;
import com.oaktree.estate.dto.CityDto;
import com.oaktree.estate.dto.CityRequest;
import com.oaktree.estate.dto.CountryAdminDto;
import com.oaktree.estate.dto.CountryRequest;
import com.oaktree.estate.dto.LocationTreeDto;
import com.oaktree.estate.dto.StateAdminDto;
import com.oaktree.estate.dto.StateRequest;
import com.oaktree.estate.repository.CityRepository;
import com.oaktree.estate.repository.CountryRepository;
import com.oaktree.estate.repository.PropertyRepository;
import com.oaktree.estate.repository.StateRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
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
    private final ActivityLogService activityLog;

    public LocationService(CityRepository cityRepository,
                           StateRepository stateRepository,
                           CountryRepository countryRepository,
                           PropertyRepository propertyRepository,
                           DtoMapper mapper,
                           ActivityLogService activityLog) {
        this.cityRepository = cityRepository;
        this.stateRepository = stateRepository;
        this.countryRepository = countryRepository;
        this.propertyRepository = propertyRepository;
        this.mapper = mapper;
        this.activityLog = activityLog;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private static String clean(String value) {
        return hasText(value) ? value.trim() : null;
    }

    private static String fmt(LocalDateTime value) {
        return value == null ? null : value.toString();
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

    // ---------------------------------------------------------------- admin

    private CountryAdminDto toAdminDto(Country country) {
        long statesCount = stateRepository.countByCountryId(country.getId());
        long citiesCount = cityRepository.countByCountryId(country.getId());
        return new CountryAdminDto(
                country.getId(),
                country.getName(),
                country.getNationality(),
                country.getCode(),
                country.getDialCode(),
                country.isFeatured(),
                statesCount,
                citiesCount,
                fmt(country.getCreatedAt()),
                fmt(country.getUpdatedAt()),
                country.getCreatedBy(),
                country.getUpdatedBy()
        );
    }

    private StateAdminDto toAdminDto(State state) {
        Country country = state.getCountry();
        long citiesCount = cityRepository.countByStateId(state.getId());
        long propertiesCount = propertyRepository.countByStateId(state.getId());
        return new StateAdminDto(
                state.getId(),
                state.getName(),
                state.getAbbreviation(),
                country != null ? country.getId() : null,
                country != null ? country.getName() : null,
                country != null ? country.getCode() : null,
                citiesCount,
                propertiesCount,
                fmt(state.getCreatedAt()),
                fmt(state.getUpdatedAt()),
                state.getCreatedBy(),
                state.getUpdatedBy()
        );
    }

    private CityAdminDto toAdminDto(City city) {
        State state = city.getState();
        Country country = city.getCountry() != null ? city.getCountry() : (state != null ? state.getCountry() : null);
        long propertiesCount = propertyRepository.countByCityId(city.getId());
        return new CityAdminDto(
                city.getId(),
                city.getName(),
                city.getSlug(),
                state != null ? state.getId() : null,
                state != null ? state.getName() : null,
                state != null ? state.getAbbreviation() : null,
                country != null ? country.getId() : null,
                country != null ? country.getName() : null,
                country != null ? country.getCode() : null,
                city.getLatitude(),
                city.getLongitude(),
                city.getImageUrl(),
                city.isFeatured(),
                propertiesCount,
                fmt(city.getCreatedAt()),
                fmt(city.getUpdatedAt()),
                city.getCreatedBy(),
                city.getUpdatedBy()
        );
    }

    private Country requireCountry(Long id) {
        return countryRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Country not found."));
    }

    private State requireState(Long id) {
        return stateRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("State not found."));
    }

    private City requireCity(Long id) {
        return cityRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("City not found."));
    }

    @Transactional(readOnly = true)
    public List<CountryAdminDto> adminCountries() {
        return countryRepository.findAllByOrderByNameAsc().stream().map(this::toAdminDto).toList();
    }

    @Transactional(readOnly = true)
    public List<StateAdminDto> adminStates() {
        return stateRepository.findAllByOrderByNameAsc().stream().map(this::toAdminDto).toList();
    }

    @Transactional(readOnly = true)
    public List<CityAdminDto> adminCities() {
        return cityRepository.findAllWithLocation().stream().map(this::toAdminDto).toList();
    }

    @Transactional
    public CountryAdminDto createCountry(CountryRequest req) {
        String name = req.name().trim();
        if (countryRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A country with this name already exists.");
        }
        String code = clean(req.code());
        if (code != null) {
            code = code.toUpperCase(java.util.Locale.ROOT);
            if (countryRepository.existsByCodeIgnoreCase(code)) {
                throw ApiException.conflict("A country with this code already exists.");
            }
        }
        Country country = Country.builder()
                .name(name)
                .nationality(clean(req.nationality()))
                .code(code)
                .dialCode(clean(req.dialCode()))
                .featured(Boolean.TRUE.equals(req.featured()))
                .build();
        Country saved = countryRepository.save(country);
        activityLog.log("location.country.created", "Created country \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public CountryAdminDto updateCountry(Long id, CountryRequest req) {
        Country country = requireCountry(id);
        String name = req.name().trim();
        if (countryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw ApiException.conflict("A country with this name already exists.");
        }
        String code = clean(req.code());
        if (code != null) {
            code = code.toUpperCase(java.util.Locale.ROOT);
            if (countryRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
                throw ApiException.conflict("A country with this code already exists.");
            }
        }
        country.setName(name);
        country.setNationality(clean(req.nationality()));
        country.setCode(code);
        country.setDialCode(clean(req.dialCode()));
        if (req.featured() != null) {
            country.setFeatured(req.featured());
        }
        AuditContext.touch(country);
        Country saved = countryRepository.save(country);
        activityLog.log("location.country.updated", "Updated country \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public void deleteCountry(Long id) {
        Country country = requireCountry(id);
        if (stateRepository.countByCountryId(id) > 0 || cityRepository.countByCountryId(id) > 0
                || propertyRepository.countByCountryId(id) > 0) {
            throw ApiException.conflict("This country still has states, cities or properties and cannot be deleted.");
        }
        countryRepository.delete(country);
        activityLog.log("location.country.deleted", "Deleted country \"" + country.getName() + "\"");
    }

    @Transactional
    public StateAdminDto createState(StateRequest req) {
        Country country = countryRepository.findById(req.countryId())
                .orElseThrow(() -> ApiException.badRequest("Selected country was not found."));
        String name = req.name().trim();
        if (stateRepository.existsByNameIgnoreCaseAndCountryId(name, country.getId())) {
            throw ApiException.conflict("A state with this name already exists in the selected country.");
        }
        State state = State.builder()
                .name(name)
                .abbreviation(clean(req.abbreviation()))
                .country(country)
                .build();
        State saved = stateRepository.save(state);
        activityLog.log("location.state.created", "Created state \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public StateAdminDto updateState(Long id, StateRequest req) {
        State state = requireState(id);
        Country country = countryRepository.findById(req.countryId())
                .orElseThrow(() -> ApiException.badRequest("Selected country was not found."));
        String name = req.name().trim();
        if (stateRepository.existsByNameIgnoreCaseAndCountryIdAndIdNot(name, country.getId(), id)) {
            throw ApiException.conflict("A state with this name already exists in the selected country.");
        }
        state.setName(name);
        state.setAbbreviation(clean(req.abbreviation()));
        state.setCountry(country);
        AuditContext.touch(state);
        State saved = stateRepository.save(state);
        activityLog.log("location.state.updated", "Updated state \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public void deleteState(Long id) {
        State state = requireState(id);
        if (cityRepository.countByStateId(id) > 0 || propertyRepository.countByStateId(id) > 0) {
            throw ApiException.conflict("This state still has cities or properties and cannot be deleted.");
        }
        stateRepository.delete(state);
        activityLog.log("location.state.deleted", "Deleted state \"" + state.getName() + "\"");
    }

    private String resolveCitySlug(String requestedSlug, String name, Long excludeId) {
        String base = hasText(requestedSlug) ? SlugUtils.slugify(requestedSlug) : SlugUtils.slugify(name);
        if (!hasText(base)) {
            base = "city";
        }
        boolean taken = excludeId == null ? cityRepository.existsBySlug(base)
                : cityRepository.existsBySlugAndIdNot(base, excludeId);
        if (taken) {
            throw ApiException.conflict("A city with this slug already exists.");
        }
        return base;
    }

    private void validateCoordinates(BigDecimal latitude, BigDecimal longitude) {
        if (latitude != null && (latitude.compareTo(BigDecimal.valueOf(-90)) < 0
                || latitude.compareTo(BigDecimal.valueOf(90)) > 0)) {
            throw ApiException.badRequest("Latitude must be between -90 and 90.");
        }
        if (longitude != null && (longitude.compareTo(BigDecimal.valueOf(-180)) < 0
                || longitude.compareTo(BigDecimal.valueOf(180)) > 0)) {
            throw ApiException.badRequest("Longitude must be between -180 and 180.");
        }
    }

    private String safeImageUrl(String imageUrl) {
        if (!hasText(imageUrl)) {
            return null;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.startsWith("/images/") || trimmed.startsWith("/uploads/")
                || trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed.length() > 480 ? trimmed.substring(0, 480) : trimmed;
        }
        throw ApiException.badRequest("Image must be a valid image URL.");
    }

    @Transactional
    public CityAdminDto createCity(CityRequest req) {
        State state = stateRepository.findById(req.stateId())
                .orElseThrow(() -> ApiException.badRequest("Selected state was not found."));
        String name = req.name().trim();
        if (cityRepository.existsByNameIgnoreCaseAndStateId(name, state.getId())) {
            throw ApiException.conflict("A city with this name already exists in the selected state.");
        }
        validateCoordinates(req.latitude(), req.longitude());
        Country country = state.getCountry();
        City city = City.builder()
                .name(name)
                .slug(resolveCitySlug(req.slug(), name, null))
                .state(state)
                .country(country)
                .latitude(req.latitude())
                .longitude(req.longitude())
                .imageUrl(safeImageUrl(req.imageUrl()))
                .featured(Boolean.TRUE.equals(req.featured()))
                .build();
        City saved = cityRepository.save(city);
        activityLog.log("location.city.created", "Created city \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public CityAdminDto updateCity(Long id, CityRequest req) {
        City city = requireCity(id);
        State state = stateRepository.findById(req.stateId())
                .orElseThrow(() -> ApiException.badRequest("Selected state was not found."));
        String name = req.name().trim();
        if (cityRepository.existsByNameIgnoreCaseAndStateIdAndIdNot(name, state.getId(), id)) {
            throw ApiException.conflict("A city with this name already exists in the selected state.");
        }
        validateCoordinates(req.latitude(), req.longitude());
        city.setName(name);
        city.setSlug(resolveCitySlug(req.slug(), name, id));
        city.setState(state);
        city.setCountry(state.getCountry());
        city.setLatitude(req.latitude());
        city.setLongitude(req.longitude());
        city.setImageUrl(safeImageUrl(req.imageUrl()));
        if (req.featured() != null) {
            city.setFeatured(req.featured());
        }
        AuditContext.touch(city);
        City saved = cityRepository.save(city);
        activityLog.log("location.city.updated", "Updated city \"" + saved.getName() + "\"");
        return toAdminDto(saved);
    }

    @Transactional
    public void deleteCity(Long id) {
        City city = requireCity(id);
        if (propertyRepository.countByCityId(id) > 0) {
            throw ApiException.conflict("This city is used by existing properties and cannot be deleted.");
        }
        cityRepository.delete(city);
        activityLog.log("location.city.deleted", "Deleted city \"" + city.getName() + "\"");
    }
}
