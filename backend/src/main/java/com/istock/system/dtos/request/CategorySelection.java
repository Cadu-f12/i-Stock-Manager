package com.istock.system.dtos.request;

import jakarta.validation.constraints.Positive;

public record CategorySelection(
        @Positive(message = "must be greater than 0") Long id
) {}
