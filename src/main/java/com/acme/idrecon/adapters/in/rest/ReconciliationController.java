package com.acme.idrecon.adapters.in.rest;

import com.acme.idrecon.application.service.ReconciliationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api")
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    public ReconciliationController(ReconciliationService reconciliationService) {
        this.reconciliationService = reconciliationService;
    }

    @PostMapping("/reconciliations")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiDtos.ReconciliationResponse reconcile() {
        return ApiMapper.toResponse(reconciliationService.reconcile());
    }

    @GetMapping("/clusters")
    public ApiDtos.ReconciliationResponse latestClusters() {
        return ApiMapper.toResponse(reconciliationService.getLatestRun());
    }

    @GetMapping("/clusters/{clusterId}")
    public ApiDtos.ClusterDetailsResponse clusterDetails(@PathVariable UUID clusterId) {
        return ApiMapper.toResponse(reconciliationService.getClusterDetails(clusterId));
    }
}
