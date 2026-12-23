package com.oaktree.estate.dto;

import java.util.List;

public record LocationTreeDto(List<CountryNode> countries) {

    public record CountryNode(Long id, String name, String code, List<StateNode> states) {
    }

    public record StateNode(Long id, String name, String abbreviation, List<CityNode> cities) {
    }

    public record CityNode(Long id, String name, String slug, String stateName, String stateAbbreviation) {
    }
}
