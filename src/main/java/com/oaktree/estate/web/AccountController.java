package com.oaktree.estate.web;

import com.oaktree.estate.dto.*;
import com.oaktree.estate.security.AccountPrincipal;
import com.oaktree.estate.service.AccountService;
import com.oaktree.estate.service.PropertyService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/account")
public class AccountController {

    private final AccountService accountService;
    private final PropertyService propertyService;

    public AccountController(AccountService accountService, PropertyService propertyService) {
        this.accountService = accountService;
        this.propertyService = propertyService;
    }

    @PutMapping("/profile")
    public AccountDto updateProfile(@AuthenticationPrincipal AccountPrincipal principal,
                                    @Valid @RequestBody UpdateProfileRequest request) {
        return accountService.updateProfile(principal.getId(), request);
    }

    @PutMapping("/password")
    public ApiMessage changePassword(@AuthenticationPrincipal AccountPrincipal principal,
                                     @Valid @RequestBody ChangePasswordRequest request) {
        accountService.changePassword(principal.getId(), request);
        return new ApiMessage("Your password has been updated.");
    }

    @GetMapping("/properties")
    public PageResponse<PropertyCardDto> myProperties(@AuthenticationPrincipal AccountPrincipal principal,
                                                      @RequestParam(required = false, defaultValue = "1") int page,
                                                      @RequestParam(required = false, defaultValue = "12") int perPage) {
        return propertyService.myProperties(principal.getId(), page, perPage);
    }

    @GetMapping("/properties/{id}")
    public PropertyDetailDto myProperty(@AuthenticationPrincipal AccountPrincipal principal,
                                        @PathVariable Long id) {
        return propertyService.ownedDetail(id, principal);
    }

    @PostMapping("/properties")
    public PropertyCardDto createProperty(@AuthenticationPrincipal AccountPrincipal principal,
                                          @Valid @RequestBody PropertyRequest request) {
        return propertyService.create(principal.getId(), principal.hasRole("ADMIN"), request);
    }

    @PutMapping("/properties/{id}")
    public PropertyCardDto updateProperty(@AuthenticationPrincipal AccountPrincipal principal,
                                          @PathVariable Long id,
                                          @Valid @RequestBody PropertyRequest request) {
        return propertyService.update(id, principal, request);
    }

    @DeleteMapping("/properties/{id}")
    public ApiMessage deleteProperty(@AuthenticationPrincipal AccountPrincipal principal,
                                     @PathVariable Long id) {
        propertyService.delete(id, principal);
        return new ApiMessage("Property deleted.");
    }

    @PostMapping("/packages/{packageId}/subscribe")
    public AccountDto subscribe(@AuthenticationPrincipal AccountPrincipal principal,
                                @PathVariable Long packageId) {
        return accountService.subscribePackage(principal.getId(), packageId);
    }

    @GetMapping("/transactions")
    public PageResponse<TransactionDto> transactions(@AuthenticationPrincipal AccountPrincipal principal,
                                                     @RequestParam(required = false, defaultValue = "1") int page,
                                                     @RequestParam(required = false, defaultValue = "10") int perPage) {
        return accountService.transactions(principal.getId(), page, perPage);
    }
}
