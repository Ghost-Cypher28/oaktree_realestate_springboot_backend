package com.oaktree.estate.security;

import com.oaktree.estate.domain.Account;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Set;

public class AccountPrincipal implements UserDetails {

    private final Long id;
    private final String email;
    private final String actor;
    private final String password;
    private final boolean enabled;
    private final Set<String> roles;

    public AccountPrincipal(Account account) {
        this.id = account.getId();
        this.email = account.getEmail();
        this.actor = account.getUsername() == null || account.getUsername().isBlank()
                ? account.getEmail()
                : account.getUsername();
        this.password = account.getPassword();
        this.enabled = account.isEnabled();
        this.roles = account.getRoles();
    }

    public Long getId() {
        return id;
    }

    public String getActor() {
        return actor;
    }

    public Set<String> getRoles() {
        return roles;
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles.stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .map(GrantedAuthority.class::cast)
                .toList();
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
