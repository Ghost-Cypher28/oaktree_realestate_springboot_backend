package com.oaktree.estate.web;

import com.oaktree.estate.dto.CityAdminDto;
import com.oaktree.estate.dto.CityRequest;
import com.oaktree.estate.dto.CountryAdminDto;
import com.oaktree.estate.dto.CountryRequest;
import com.oaktree.estate.dto.StateAdminDto;
import com.oaktree.estate.dto.StateRequest;
import com.oaktree.estate.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/locations")
public class AdminLocationController {

    private final LocationService locationService;

    public AdminLocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/countries")
    public List<CountryAdminDto> countries() {
        return locationService.adminCountries();
    }

    @PostMapping("/countries")
    public ResponseEntity<CountryAdminDto> createCountry(@Valid @RequestBody CountryRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createCountry(request));
    }

    @PutMapping("/countries/{id}")
    public CountryAdminDto updateCountry(@PathVariable Long id, @Valid @RequestBody CountryRequest request) {
        return locationService.updateCountry(id, request);
    }

    @DeleteMapping("/countries/{id}")
    public ResponseEntity<Void> deleteCountry(@PathVariable Long id) {
        locationService.deleteCountry(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/states")
    public List<StateAdminDto> states() {
        return locationService.adminStates();
    }

    @PostMapping("/states")
    public ResponseEntity<StateAdminDto> createState(@Valid @RequestBody StateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createState(request));
    }

    @PutMapping("/states/{id}")
    public StateAdminDto updateState(@PathVariable Long id, @Valid @RequestBody StateRequest request) {
        return locationService.updateState(id, request);
    }

    @DeleteMapping("/states/{id}")
    public ResponseEntity<Void> deleteState(@PathVariable Long id) {
        locationService.deleteState(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/cities")
    public List<CityAdminDto> cities() {
        return locationService.adminCities();
    }

    @PostMapping("/cities")
    public ResponseEntity<CityAdminDto> createCity(@Valid @RequestBody CityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(locationService.createCity(request));
    }

    @PutMapping("/cities/{id}")
    public CityAdminDto updateCity(@PathVariable Long id, @Valid @RequestBody CityRequest request) {
        return locationService.updateCity(id, request);
    }

    @DeleteMapping("/cities/{id}")
    public ResponseEntity<Void> deleteCity(@PathVariable Long id) {
        locationService.deleteCity(id);
        return ResponseEntity.noContent().build();
    }
}
