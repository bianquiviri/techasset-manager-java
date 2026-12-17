package com.acme.idrecon.adapters.in.rest;

import com.acme.idrecon.application.service.IdentityRegistryService;
import com.acme.idrecon.application.service.RegisterSourceCommand;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/sources")
public class SourceController {

    private final IdentityRegistryService registryService;

    public SourceController(IdentityRegistryService registryService) {
        this.registryService = registryService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.SourceResponse register(@Valid @RequestBody ApiDtos.RegisterSourceRequest request) {
        return ApiMapper.toResponse(registryService.registerSource(new RegisterSourceCommand(request.sourceCode(), request.name())));
    }

    @GetMapping
    public List<ApiDtos.SourceResponse> list() {
        return registryService.listSources().stream().map(ApiMapper::toResponse).toList();
    }
}
