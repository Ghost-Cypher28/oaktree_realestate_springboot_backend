package com.oaktree.estate.dto;

public record AuthResponse(String token, String tokenType, AccountDto account) {
}
