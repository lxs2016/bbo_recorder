package com.ambition.bbo.api.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

public record SymbolsRequest(
        @NotEmpty
        @Size(max = 1000)
        List<String> symbols
) {
}
