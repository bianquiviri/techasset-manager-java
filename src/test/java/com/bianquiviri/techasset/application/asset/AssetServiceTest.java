package com.bianquiviri.techasset.application.asset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.bianquiviri.techasset.application.asset.port.AssetRepositoryPort;
import com.bianquiviri.techasset.domain.asset.Asset;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import com.bianquiviri.techasset.domain.asset.AssetTagAlreadyExistsException;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class AssetServiceTest {

    private AssetRepositoryPort repository;
    private AssetService service;

    @BeforeEach
    void setUp() {
        repository = Mockito.mock(AssetRepositoryPort.class);
        service = new AssetService(repository);
    }

    @Test
    void create_rejectsDuplicateTag() {
        when(repository.existsByAssetTag("LAP-1")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new AssetCommand("LAP-1", "Dell", "Laptop", null, LocalDate.of(2024,1,1), null)))
                .isInstanceOf(AssetTagAlreadyExistsException.class);
    }

    @Test
    void create_savesAvailableAsset() {
        when(repository.existsByAssetTag("LAP-1")).thenReturn(false);
        when(repository.save(any(Asset.class))).thenAnswer(inv -> {
            Asset a = inv.getArgument(0);
            return new Asset(1L, a.getAssetTag(), a.getName(), a.getCategory(), a.getSerialNumber(), a.getStatus(), a.getPurchaseDate(), a.getNotes(), 0L);
        });

        AssetResponse response = service.create(new AssetCommand("LAP-1", "Dell", "Laptop", "SN", LocalDate.of(2024,1,1), "n"));

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.status()).isEqualTo(AssetStatus.AVAILABLE);
        ArgumentCaptor<Asset> captor = ArgumentCaptor.forClass(Asset.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getAssetTag()).isEqualTo("LAP-1");
    }

    @Test
    void changeStatus_appliesDomainTransition() {
        Asset existing = new Asset(10L, "LAP-10", "Dell", "Laptop", null, AssetStatus.AVAILABLE, null, null, 0L);
        when(repository.findById(10L)).thenReturn(Optional.of(existing));
        when(repository.save(any(Asset.class))).thenAnswer(inv -> inv.getArgument(0));

        AssetResponse response = service.changeStatus(10L, AssetStatus.ASSIGNED);

        assertThat(response.status()).isEqualTo(AssetStatus.ASSIGNED);
    }
}
