package com.bianquiviri.techasset;

import static org.assertj.core.api.Assertions.assertThat;

import com.bianquiviri.techasset.application.asset.AssetCommand;
import com.bianquiviri.techasset.application.asset.AssetService;
import com.bianquiviri.techasset.domain.asset.AssetStatus;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(classes = TechAssetManagerApplication.class)
class TechAssetManagerApplicationTests {

    @Autowired
    private AssetService assetService;

    @Test
    void contextLoads_andServiceSupportsLifecycle() {
        var created = assetService.create(new AssetCommand("APP-IT-1", "Mac Mini Test", "Desktop", "MM-1", LocalDate.of(2024, 6, 1), "integration"));
        assertThat(created.status()).isEqualTo(AssetStatus.AVAILABLE);

        var assigned = assetService.changeStatus(created.id(), AssetStatus.ASSIGNED);
        assertThat(assigned.status()).isEqualTo(AssetStatus.ASSIGNED);

        var found = assetService.getById(created.id());
        assertThat(found.assetTag()).isEqualTo("APP-IT-1");
    }
}
