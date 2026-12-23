package com.oaktree.estate.web;

import com.oaktree.estate.dto.AgentDetailDto;
import com.oaktree.estate.dto.AgentDto;
import com.oaktree.estate.service.AgentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public List<AgentDto> list(@RequestParam(required = false) Boolean featured) {
        return agentService.listAgents(featured);
    }

    @GetMapping("/{username}")
    public AgentDetailDto detail(@PathVariable String username) {
        return agentService.getAgent(username);
    }
}
