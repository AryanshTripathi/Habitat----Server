package com.habitat.server.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The password is required again so a stolen token alone cannot erase an account. */
public record DeleteAccountRequest(@NotBlank @Size(max = 72) String password) {}
