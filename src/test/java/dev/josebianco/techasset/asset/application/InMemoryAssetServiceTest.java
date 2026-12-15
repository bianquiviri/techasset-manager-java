package dev.josebianco.techasset.asset.application;

import dev.josebianco.techasset.asset.domain.AssetRecord;
import dev.josebianco.techasset.asset.domain.AssetStatus;
import dev.josebianco.techasset.asset.infrastructure.InMemoryAssetService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class InMemoryAssetServiceTest {

    @Test
    void seedsDemoAssets() {
        InMemoryAssetService service = new InMemoryAssetService();
        assertFalse(service.list("").isEmpty());
        assertTrue(service.list("macbook").stream().anyMatch(a -> a.assetTag().equals("LAP-1001")));
    }

    @Test
    void createsAndFindsAsset() {
        InMemoryAssetService service = new InMemoryAssetService();
        AssetRecord created = service.create(new AssetCommand.CreateAsset(
                "TAB-4001", "iPad Air", "Tablet", AssetStatus.AVAILABLE, "SN-TAB-1", null, "Demo device"));

        assertNotNull(created.id());
        assertEquals("TAB-4001", created.assetTag());
        assertTrue(service.getById(created.id()).isPresent());
        assertEquals(1, service.list("TAB-4001").size());
    }

    @Test
    void updatesAsset() {
        InMemoryAssetService service = new InMemoryAssetService();
        AssetRecord existing = service.list("LAP-1001").get(0);

        AssetRecord updated = service.update(new AssetCommand.UpdateAsset(
                existing.id(), existing.assetTag(), "MacBook Pro 14 M3", existing.type(),
                AssetStatus.MAINTENANCE, existing.serialNumber(), existing.assignedTo(), "Reassigned for repair"));

        assertEquals("MacBook Pro 14 M3", updated.name());
        assertEquals(AssetStatus.MAINTENANCE, updated.status());
        assertEquals("Reassigned for repair", updated.notes());
        assertEquals(existing.createdAt(), updated.updatedAt() == null ? null : existing.createdAt());
    }

    @Test
    void rejectsDuplicateTag() {
        InMemoryAssetService service = new InMemoryAssetService();
        assertThrows(AssetValidationException.class, () -> service.create(new AssetCommand.CreateAsset(
                "LAP-1001", "Dup", "Laptop", AssetStatus.AVAILABLE, null, null, null)));
    }

    @Test
    void rejectsInvalidCreate() {
        InMemoryAssetService service = new InMemoryAssetService();
        assertThrows(AssetValidationException.class, () -> service.create(new AssetCommand.CreateAsset(
                "X", "", "Laptop", AssetStatus.AVAILABLE, null, null, null)));
    }
}
