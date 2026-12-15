package dev.josebianco.techasset.asset.infrastructure;

import dev.josebianco.techasset.asset.application.AssetCommand;
import dev.josebianco.techasset.asset.application.AssetNotFoundException;
import dev.josebianco.techasset.asset.application.AssetService;
import dev.josebianco.techasset.asset.application.AssetValidationException;
import dev.josebianco.techasset.asset.domain.AssetRecord;
import dev.josebianco.techasset.asset.domain.AssetStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Temporary in-memory adapter implementing the AssetService port.
 * Replaced by a persistence adapter when backend/JPA work lands.
 */
@Service
public class InMemoryAssetService implements AssetService {

    private final Map<UUID, AssetRecord> store = new ConcurrentHashMap<>();

    public InMemoryAssetService() {
        seed();
    }

    @Override
    public synchronized List<AssetRecord> list(String query) {
        String q = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return store.values().stream()
                .filter(a -> q.isEmpty() || matches(a, q))
                .sorted(Comparator.comparing(AssetRecord::updatedAt).reversed())
                .toList();
    }

    @Override
    public Optional<AssetRecord> getById(UUID id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public synchronized AssetRecord create(AssetCommand.CreateAsset command) {
        validate(command.assetTag(), command.name(), command.type(), command.status());
        ensureUniqueTag(command.assetTag(), null);
        Instant now = Instant.now();
        AssetRecord record = new AssetRecord(
                UUID.randomUUID(),
                command.assetTag().trim(),
                command.name().trim(),
                command.type().trim(),
                command.status(),
                trimToNull(command.serialNumber()),
                trimToNull(command.assignedTo()),
                trimToNull(command.notes()),
                now,
                now
        );
        store.put(record.id(), record);
        return record;
    }

    @Override
    public synchronized AssetRecord update(AssetCommand.UpdateAsset command) {
        if (command.id() == null || !store.containsKey(command.id())) {
            throw new AssetNotFoundException(command.id());
        }
        validate(command.assetTag(), command.name(), command.type(), command.status());
        ensureUniqueTag(command.assetTag(), command.id());
        AssetRecord existing = store.get(command.id());
        AssetRecord updated = new AssetRecord(
                existing.id(),
                command.assetTag().trim(),
                command.name().trim(),
                command.type().trim(),
                command.status(),
                trimToNull(command.serialNumber()),
                trimToNull(command.assignedTo()),
                trimToNull(command.notes()),
                existing.createdAt(),
                Instant.now()
        );
        store.put(updated.id(), updated);
        return updated;
    }

    private static boolean matches(AssetRecord a, String q) {
        return contains(a.assetTag(), q)
                || contains(a.name(), q)
                || contains(a.type(), q)
                || contains(a.status().name(), q)
                || contains(a.serialNumber(), q)
                || contains(a.assignedTo(), q);
    }

    private static boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(q);
    }

    private static void validate(String assetTag, String name, String type, AssetStatus status) {
        if (assetTag == null || assetTag.trim().length() < 3) {
            throw new AssetValidationException("Asset tag must be at least 3 characters.");
        }
        if (name == null || name.trim().isBlank()) {
            throw new AssetValidationException("Name is required.");
        }
        if (type == null || type.trim().isBlank()) {
            throw new AssetValidationException("Type is required.");
        }
        if (status == null) {
            throw new AssetValidationException("Status is required.");
        }
    }

    private void ensureUniqueTag(String assetTag, UUID selfId) {
        String normalized = assetTag.trim().toLowerCase(Locale.ROOT);
        boolean exists = store.values().stream()
                .anyMatch(a -> !a.id().equals(selfId) && a.assetTag().toLowerCase(Locale.ROOT).equals(normalized));
        if (exists) {
            throw new AssetValidationException("Asset tag already exists: " + assetTag.trim());
        }
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private void seed() {
        create(new AssetCommand.CreateAsset("LAP-1001", "MacBook Pro 14", "Laptop", AssetStatus.ASSIGNED, "MBP14-2024-001", "Ana Perez", "Primary engineering laptop"));
        create(new AssetCommand.CreateAsset("MON-2001", "Dell UltraSharp 27", "Monitor", AssetStatus.AVAILABLE, "DELL-U2723-8841", null, "Spare monitor"));
        create(new AssetCommand.CreateAsset("SRV-3001", "Lab Proxmox Node", "Server", AssetStatus.MAINTENANCE, "PX-NODE-01", "Infra Team", "Disk replacement scheduled"));
    }
}
