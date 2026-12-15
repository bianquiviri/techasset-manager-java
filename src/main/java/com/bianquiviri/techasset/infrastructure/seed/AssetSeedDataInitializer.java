package com.bianquiviri.techasset.infrastructure.seed;

import com.bianquiviri.techasset.application.asset.port.AssetRepositoryPort;
import com.bianquiviri.techasset.domain.asset.Asset;
import java.time.LocalDate;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class AssetSeedDataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(AssetSeedDataInitializer.class);

    private final AssetRepositoryPort repository;

    public AssetSeedDataInitializer(AssetRepositoryPort repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (!repository.findAll(null).isEmpty()) {
            log.info("Asset seed skipped: data already present");
            return;
        }

        List<Asset> seeds = List.of(
                Asset.newAsset("LAP-1001", "Dell Latitude 7440", "Laptop", "DL7440-AR-001", LocalDate.of(2024, 3, 10), "Primary engineering laptop"),
                Asset.newAsset("LAP-1002", "Lenovo ThinkPad T14", "Laptop", "LT14-AR-002", LocalDate.of(2023, 11, 2), "Spare laptop for QA"),
                Asset.newAsset("MON-2001", "Dell UltraSharp 27", "Monitor", "DU27-AR-010", LocalDate.of(2022, 8, 15), "Office monitor"),
                Asset.newAsset("NET-3001", "Cisco Catalyst 9200", "Network", "CC9200-AR-777", LocalDate.of(2021, 5, 20), "Lab switch (fictional inventory)"),
                Asset.newAsset("PHN-4001", "iPhone SE (Demo)", "Mobile", "IPHSE-AR-555", LocalDate.of(2024, 1, 8), "Test device with synthetic data only")
        );

        // Realistic demo states (domain transitions).
        seeds.get(1).assign();
        seeds.get(3).sendToMaintenance();

        seeds.forEach(repository::save);
        log.info("Seeded {} fictional assets", seeds.size());
    }
}
