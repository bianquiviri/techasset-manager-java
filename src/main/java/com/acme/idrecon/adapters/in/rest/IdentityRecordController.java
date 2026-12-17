package com.acme.idrecon.adapters.in.rest;

import com.acme.idrecon.application.service.IdentityRegistryService;
import com.acme.idrecon.domain.model.DataSource;
import com.acme.idrecon.domain.model.IdentityRecord;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class IdentityRecordController {

    private final IdentityRegistryService registryService;

    public IdentityRecordController(IdentityRegistryService registryService) {
        this.registryService = registryService;
    }

    @PostMapping("/sources/{sourceCode}/records")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.IdentityRecordResponse register(@PathVariable String sourceCode,
                                                   @Valid @RequestBody ApiDtos.RegisterIdentityRecordRequest request) {
        IdentityRecord record = registryService.registerIdentityRecord(ApiMapper.toCommand(sourceCode, request));
        DataSource source = registryService.getSourceByCode(sourceCode);
        return ApiMapper.toResponse(record, source.getSourceCode().value());
    }

    @GetMapping("/records")
    public List<ApiDtos.IdentityRecordResponse> list(@RequestParam(required = false) String sourceCode) {
        Map<UUID, String> sourceCodes = registryService.listSources().stream()
                .collect(Collectors.toMap(DataSource::getId, s -> s.getSourceCode().value()));
        List<IdentityRecord> records = registryService.listIdentityRecords(sourceCode);
        return records.stream()
                .map(r -> ApiMapper.toResponse(r, sourceCodes.getOrDefault(r.getSourceId(), "UNKNOWN")))
                .toList();
    }

    @GetMapping("/records/{recordId}")
    public ApiDtos.IdentityRecordResponse get(@PathVariable UUID recordId) {
        IdentityRecord record = registryService.getIdentityRecord(recordId);
        Map<UUID, String> sourceCodes = registryService.listSources().stream()
                .collect(Collectors.toMap(DataSource::getId, s -> s.getSourceCode().value()));
        return ApiMapper.toResponse(record, sourceCodes.getOrDefault(record.getSourceId(), "UNKNOWN"));
    }
}
