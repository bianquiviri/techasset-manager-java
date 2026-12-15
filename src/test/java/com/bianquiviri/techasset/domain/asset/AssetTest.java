package com.bianquiviri.techasset.domain.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bianquiviri.techasset.domain.shared.DomainValidationException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AssetTest {

    @Test
    void newAsset_startsAvailable_andNormalizesFields() {
        Asset asset = Asset.newAsset("  LAP-1  ", "  Dell  ", " Laptop ", " SN1 ", LocalDate.of(2024, 1, 1), " note ");

        assertThat(asset.getAssetTag()).isEqualTo("LAP-1");
        assertThat(asset.getName()).isEqualTo("Dell");
        assertThat(asset.getCategory()).isEqualTo("Laptop");
        assertThat(asset.getSerialNumber()).isEqualTo("SN1");
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.AVAILABLE);
    }

    @Test
    void lifecycleTransitions_followBusinessRules() {
        Asset asset = Asset.newAsset("LAP-2", "Lenovo", "Laptop", null, null, null);

        asset.assign();
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.ASSIGNED);

        asset.sendToMaintenance();
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.IN_MAINTENANCE);

        asset.markAvailable();
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.AVAILABLE);

        asset.retire();
        assertThat(asset.getStatus()).isEqualTo(AssetStatus.RETIRED);
    }

    @Test
    void invalidTransition_isRejected() {
        Asset asset = Asset.newAsset("LAP-3", "HP", "Laptop", null, null, null);
        asset.retire();

        assertThatThrownBy(asset::markAvailable)
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("Invalid asset status transition");
    }

    @Test
    void retiredAsset_cannotBeUpdated() {
        Asset asset = Asset.newAsset("LAP-4", "HP", "Laptop", null, null, null);
        asset.retire();

        assertThatThrownBy(() -> asset.updateDetails("New", "Laptop", null, null, null))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("Retired asset cannot be modified");
    }

    @Test
    void validation_rejectsMissingRequiredFields() {
        assertThatThrownBy(() -> Asset.newAsset(" ", "Name", "Cat", null, null, null))
                .isInstanceOf(DomainValidationException.class)
                .hasMessageContaining("assetTag is required");
    }
}
