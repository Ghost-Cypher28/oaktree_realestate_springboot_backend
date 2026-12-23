package com.oaktree.estate.web;

import com.oaktree.estate.dto.CityDto;
import com.oaktree.estate.dto.LocationTreeDto;
import com.oaktree.estate.service.LocationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/locations")
public class LocationController {

    private final LocationService locationService;

    public LocationController(LocationService locationService) {
        this.locationService = locationService;
    }

    @GetMapping("/cities")
    public List<CityDto> cities(@RequestParam(required = false) String keyword) {
        return locationService.cities(keyword);
    }

    @GetMapping("/cities/featured")
    public List<CityDto> featuredCities() {
        return locationService.featuredCities();
    }

    @GetMapping("/cities/{slug}")
    public CityDto city(@PathVariable String slug) {
        return locationService.cityBySlug(slug);
    }

    @GetMapping("/states/{stateId}/cities")
    public List<CityDto> citiesByState(@PathVariable Long stateId) {
        return locationService.citiesByState(stateId);
    }

    @GetMapping("/tree")
    public LocationTreeDto tree() {
        return locationService.tree();
    }
}
