package com.bianquiviri.techasset.application.asset;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record AssetCommand(
        @NotBlank @Size(max = 50) String assetTag,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 80) String category,
        @Size(max = 120) String serialNumber,
        @PastOrPresent LocalDate purchaseDate,
        @Size(max = 1000) String notes
) {}
