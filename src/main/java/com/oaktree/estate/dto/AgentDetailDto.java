package com.oaktree.estate.dto;

import java.util.List;

public record AgentDetailDto(AgentDto agent, List<PropertyCardDto> properties) {
}
