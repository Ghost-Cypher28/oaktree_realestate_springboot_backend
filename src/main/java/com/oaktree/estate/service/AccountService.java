package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.common.AuditContext;
import com.oaktree.estate.domain.Account;
import com.oaktree.estate.domain.PackagePlan;
import com.oaktree.estate.domain.Transaction;
import com.oaktree.estate.dto.AccountDto;
import com.oaktree.estate.dto.ChangePasswordRequest;
import com.oaktree.estate.dto.PageResponse;
import com.oaktree.estate.dto.TransactionDto;
import com.oaktree.estate.dto.UpdateProfileRequest;
import com.oaktree.estate.repository.AccountRepository;
import com.oaktree.estate.repository.PackagePlanRepository;
import com.oaktree.estate.repository.PropertyRepository;
import com.oaktree.estate.repository.TransactionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final PropertyRepository propertyRepository;
    private final PackagePlanRepository packageRepository;
    private final TransactionRepository transactionRepository;
    private final PasswordEncoder passwordEncoder;
    private final DtoMapper mapper;

    public AccountService(AccountRepository accountRepository,
                          PropertyRepository propertyRepository,
                          PackagePlanRepository packageRepository,
                          TransactionRepository transactionRepository,
                          PasswordEncoder passwordEncoder,
                          DtoMapper mapper) {
        this.accountRepository = accountRepository;
        this.propertyRepository = propertyRepository;
        this.packageRepository = packageRepository;
        this.transactionRepository = transactionRepository;
        this.passwordEncoder = passwordEncoder;
        this.mapper = mapper;
    }

    private Account requireAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Account not found."));
    }

    private String safeAvatar(String avatarUrl) {
        if (avatarUrl == null || avatarUrl.isBlank()) {
            return null;
        }
        String trimmed = avatarUrl.trim();
        if (trimmed.startsWith("/images/") || trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
            return trimmed.length() > 480 ? trimmed.substring(0, 480) : trimmed;
        }
        throw ApiException.badRequest("Avatar must be a valid image URL.");
    }

    @Transactional
    public AccountDto updateProfile(Long accountId, UpdateProfileRequest req) {
        Account account = requireAccount(accountId);
        String email = req.email().trim().toLowerCase();
        String username = req.username().trim();

        accountRepository.findByEmailIgnoreCase(email).ifPresent(existing -> {
            if (!existing.getId().equals(accountId)) {
                throw ApiException.conflict("That email is already used by another account.");
            }
        });
        accountRepository.findByUsernameIgnoreCase(username).ifPresent(existing -> {
            if (!existing.getId().equals(accountId)) {
                throw ApiException.conflict("That username is already taken.");
            }
        });

        account.setFirstName(req.firstName().trim());
        account.setLastName(req.lastName().trim());
        account.setUsername(username);
        account.setEmail(email);
        account.setPhone(req.phone() == null || req.phone().isBlank() ? null : req.phone().trim());
        account.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        account.setAvatarUrl(safeAvatar(req.avatarUrl()));
        account.setDob(req.dob());
        AuditContext.touch(account);
        Account saved = accountRepository.save(account);
        return mapper.account(saved, propertyRepository.countByAuthorId(saved.getId()));
    }

    @Transactional
    public void changePassword(Long accountId, ChangePasswordRequest req) {
        Account account = requireAccount(accountId);
        if (!passwordEncoder.matches(req.currentPassword(), account.getPassword())) {
            throw ApiException.badRequest("Your current password is incorrect.");
        }
        if (req.confirmPassword() != null && !req.confirmPassword().equals(req.newPassword())) {
            throw ApiException.badRequest("New password confirmation does not match.");
        }
        if (req.newPassword().equals(req.currentPassword())) {
            throw ApiException.badRequest("Choose a new password that is different from the current one.");
        }
        account.setPassword(passwordEncoder.encode(req.newPassword()));
        AuditContext.touch(account);
        accountRepository.save(account);
    }

    @Transactional
    public AccountDto subscribePackage(Long accountId, Long packageId) {
        Account account = requireAccount(accountId);
        PackagePlan plan = packageRepository.findById(packageId)
                .orElseThrow(() -> ApiException.notFound("Package not found."));

        account.setCredits(account.getCredits() + plan.getCredits());
        AuditContext.touch(account);
        accountRepository.save(account);

        Transaction transaction = Transaction.builder()
                .account(account)
                .packageName(plan.getName())
                .amount(plan.getPrice())
                .credits(plan.getCredits())
                .status("completed")
                .build();
        transactionRepository.save(transaction);

        return mapper.account(account, propertyRepository.countByAuthorId(account.getId()));
    }

    @Transactional(readOnly = true)
    public PageResponse<TransactionDto> transactions(Long accountId, int page, int perPage) {
        int normalizedPage = Math.max(1, page);
        int normalizedPerPage = Math.min(48, Math.max(1, perPage));
        Page<Transaction> result = transactionRepository.findByAccountIdOrderByCreatedAtDesc(
                accountId, PageRequest.of(normalizedPage - 1, normalizedPerPage));
        return PageResponse.of(result.getContent().stream().map(mapper::transaction).toList(),
                normalizedPage, normalizedPerPage, result.getTotalElements());
    }
}
