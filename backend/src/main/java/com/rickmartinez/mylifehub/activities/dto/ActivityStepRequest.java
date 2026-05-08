package com.rickmartinez.mylifehub.activities.dto;

import jakarta.validation.constraints.NotBlank;

public record ActivityStepRequest(
        @NotBlank String description,
        int position
) {}