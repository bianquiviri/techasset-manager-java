package com.bianquiviri.techasset.infrastructure.persistence.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.bianquiviri.techasset.domain.asset.Asset;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
@Import(JpaAssetRepositoryAdapter.class)
class JpaAssetRepositoryAdapterIT {

    @Autowired
    private JpaAssetRepositoryAdapter adapter;

    @Test
    void saveAndFind_persistsAsset() {
        Asset saved = adapter.save(Asset.newAsset("LAP-IT-1", "Dell Latitude", "Laptop", "SN-1", LocalDate.of(2024, 2, 2), "demo"));

        assertThat(saved.getId()).isNotNull();
        assertThat(adapter.findById(saved.getId())).isPresent();
        assertThat(adapter.findByAssetTag("lap-it-1")).isPresent();
        assertThat(adapter.findAll("dell")).extracting(Asset::getAssetTag).contains("LAP-IT-1");
    }

    @Test
    void uniqueAssetTag_isEnforcedByDatabase() {
        adapter.save(Asset.newAsset("LAP-IT-2", "Dell", "Laptop", null, null, null));

        assertThatThrownBy(() -> adapter.save(Asset.newAsset("LAP-IT-2", "Other", "Laptop", null, null, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_updatesStatusAndKeepsVersion() {
        Asset saved = adapter.save(Asset.newAsset("LAP-IT-3", "Lenovo", "Laptop", null, null, null));
        Asset assigned = new Asset(saved.getId(), saved.getAssetTag(), saved.getName(), saved.getCategory(),
                saved.getSerialNumber(), AssetStatus.ASSIGNED, saved.getPurchaseDate(), saved.getNotes(), saved.getVersion());

        Asset updated = adapter.save(assigned);

        assertThat(updated.getStatus()).isEqualTo(AssetStatus.ASSIGNED);
        assertThat(updated.getVersion()).isNotNull();
    }
}
