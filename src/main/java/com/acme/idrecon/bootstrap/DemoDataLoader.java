package com.acme.idrecon.bootstrap;

import com.acme.idrecon.application.service.IdentityRegistryService;
import com.acme.idrecon.application.service.ReconciliationService;
import com.acme.idrecon.application.service.RegisterIdentityRecordCommand;
import com.acme.idrecon.application.service.RegisterSourceCommand;
import com.acme.idrecon.domain.exception.ConflictException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
@Order(10)
public class DemoDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataLoader.class);

    private final IdentityRegistryService registryService;
    private final ReconciliationService reconciliationService;
    private final boolean enabled;

    public DemoDataLoader(IdentityRegistryService registryService,
                          ReconciliationService reconciliationService,
                          @Value("${app.demo-data.enabled:false}") boolean enabled) {
        this.registryService = registryService;
        this.reconciliationService = reconciliationService;
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        log.info("Loading synthetic demo data");
        registerSource("CRM", "Customer CRM");
        registerSource("BILLING", "Billing System");
        registerSource("SUPPORT", "Support Desk");

        registerRecord(new RegisterIdentityRecordCommand(
                "CRM", "CRM-1001", "Alicia Example",
                Map.of("segment", "retail", "country", "UY"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "GLOBAL", "ID-1001"),
                        new RegisterIdentityRecordCommand.ReferenceCommand("EMAIL", "GLOBAL", "alicia.example@test.local")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "BILLING", "BILL-77", "A. Example",
                Map.of("plan", "gold"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "GLOBAL", "ID-1001"),
                        new RegisterIdentityRecordCommand.ReferenceCommand("PHONE", "GLOBAL", "+598-000-1001")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "SUPPORT", "TICKET-9", "Alicia E.",
                Map.of("tier", "priority"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("EMAIL", "GLOBAL", "alicia.example@test.local")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "CRM", "CRM-2002", "Bruno Sample",
                Map.of("segment", "enterprise"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "GLOBAL", "ID-2002"),
                        new RegisterIdentityRecordCommand.ReferenceCommand("EMAIL", "GLOBAL", "bruno.sample@test.local")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "BILLING", "BILL-88", "Bruno S.",
                Map.of("plan", "basic"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("EMAIL", "GLOBAL", "bruno.sample@test.local")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "CRM", "CRM-3003", "Carla Demo",
                Map.of("segment", "retail"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "GLOBAL", "ID-3003")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "SUPPORT", "TICKET-77", "Carlos Different",
                Map.of("note", "same local id but different namespace - must not match"),
                Set.of(
                        new RegisterIdentityRecordCommand.ReferenceCommand("NATIONAL_ID", "OTHER", "ID-1001")
                )));

        registerRecord(new RegisterIdentityRecordCommand(
                "SUPPORT", "TICKET-88", "Dana NoRefs",
                Map.of("note", "record without verified references"),
                Set.of()
        ));

        try {
            reconciliationService.reconcile();
            log.info("Synthetic demo data loaded and initial reconciliation completed");
        } catch (Exception e) {
            log.warn("Demo data loaded but initial reconciliation failed: {}", e.getMessage());
        }
    }

    private void registerSource(String code, String name) {
        try {
            registryService.registerSource(new RegisterSourceCommand(code, name));
        } catch (ConflictException ignored) {
            log.debug("Demo source {} already exists", code);
        }
    }

    private void registerRecord(RegisterIdentityRecordCommand command) {
        try {
            registryService.registerIdentityRecord(command);
        } catch (ConflictException ignored) {
            log.debug("Demo record {}/{} already exists", command.sourceCode(), command.externalIdentifier());
        }
    }
}
