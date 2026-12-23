package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.domain.Account;
import com.oaktree.estate.dto.AgentDetailDto;
import com.oaktree.estate.dto.AgentDto;
import com.oaktree.estate.repository.AccountRepository;
import com.oaktree.estate.repository.PropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class AgentService {

    private final AccountRepository accountRepository;
    private final PropertyRepository propertyRepository;
    private final DtoMapper mapper;

    public AgentService(AccountRepository accountRepository,
                        PropertyRepository propertyRepository,
                        DtoMapper mapper) {
        this.accountRepository = accountRepository;
        this.propertyRepository = propertyRepository;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<AgentDto> listAgents(Boolean featured) {
        List<Account> agents = Boolean.TRUE.equals(featured)
                ? accountRepository.findByRolesContainingAndFeaturedTrue("AGENT")
                : accountRepository.findByRolesContaining("AGENT");
        return agents.stream()
                .map(account -> mapper.agent(account, propertyRepository
                        .countByAuthorIdAndPublishedTrueAndModeration(account.getId(), "approved")))
                .sorted(Comparator.comparing(AgentDto::featured).reversed()
                        .thenComparing(Comparator.comparingLong(AgentDto::propertiesCount).reversed())
                        .thenComparing(AgentDto::name))
                .toList();
    }

    @Transactional(readOnly = true)
    public AgentDetailDto getAgent(String username) {
        Account account = accountRepository.findByUsernameIgnoreCase(username)
                .filter(a -> a.getRoles().contains("AGENT"))
                .orElseThrow(() -> ApiException.notFound("Agent not found."));
        long count = propertyRepository.countByAuthorIdAndPublishedTrueAndModeration(account.getId(), "approved");
        return new AgentDetailDto(
                mapper.agent(account, count),
                propertyRepository.findByAuthorIdAndPublishedTrueAndModerationOrderByCreatedAtDesc(account.getId(), "approved")
                        .stream().map(mapper::card).toList()
        );
    }
}
