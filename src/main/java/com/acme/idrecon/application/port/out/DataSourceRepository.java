package com.acme.idrecon.application.port.out;

import com.acme.idrecon.domain.model.DataSource;
import com.acme.idrecon.domain.model.SourceCode;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DataSourceRepository {
    DataSource save(DataSource dataSource);

    Optional<DataSource> findById(UUID id);

    Optional<DataSource> findByCode(SourceCode sourceCode);

    List<DataSource> findAll();
}
