package com.bianquiviri.techasset.infrastructure.persistence.asset;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataAssetRepository extends JpaRepository<AssetEntity, Long> {
    Optional<AssetEntity> findByAssetTagIgnoreCase(String assetTag);
    boolean existsByAssetTagIgnoreCase(String assetTag);

    @Query("""
            select a from AssetEntity a
            where (:q is null or :q = ''
               or lower(a.assetTag) like lower(concat('%', :q, '%'))
               or lower(a.name) like lower(concat('%', :q, '%'))
               or lower(a.category) like lower(concat('%', :q, '%'))
               or lower(coalesce(a.serialNumber, '')) like lower(concat('%', :q, '%')))
            order by a.id desc
            """)
    List<AssetEntity> search(@Param("q") String q);
}
