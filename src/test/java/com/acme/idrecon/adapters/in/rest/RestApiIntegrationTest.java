package com.acme.idrecon.adapters.in.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = com.acme.idrecon.bootstrap.IdentityReconciliationApplication.class)
@AutoConfigureMockMvc
class RestApiIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Autowired
    DataSource dataSource;

    @BeforeEach
    void clean() throws Exception {
        try (Connection c = dataSource.getConnection(); Statement st = c.createStatement()) {
            st.execute("DELETE FROM cluster_evidence");
            st.execute("DELETE FROM cluster_members");
            st.execute("DELETE FROM identity_clusters");
            st.execute("DELETE FROM reconciliation_runs");
            st.execute("DELETE FROM identity_references");
            st.execute("DELETE FROM identity_records");
            st.execute("DELETE FROM data_sources");
        }
    }

    @Test
    void registersSourceAndRejectsDuplicate() throws Exception {
        mockMvc.perform(post("/api/sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceCode":"CRM","name":"CRM System"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sourceCode").value("CRM"));

        mockMvc.perform(post("/api/sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceCode":"CRM","name":"Duplicate"}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message", containsString("already exists")));
    }

    @Test
    void validatesRequiredFields() throws Exception {
        mockMvc.perform(post("/api/sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"sourceCode":"","name":"CRM"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registersRecordsAndRejectsDuplicateExternalIdWithinSource() throws Exception {
        createSource("CRM", "CRM System");

        mockMvc.perform(post("/api/sources/CRM/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordJson("EXT-1", "Alice", "NATIONAL_ID", "GLOBAL", "ID-1")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.externalIdentifier").value("EXT-1"))
                .andExpect(jsonPath("$.verifiedReferences", hasSize(1)));

        mockMvc.perform(post("/api/sources/CRM/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordJson("EXT-1", "Alice 2", "NATIONAL_ID", "GLOBAL", "ID-99")))
                .andExpect(status().isConflict());
    }

    @Test
    void reconciliationBuildsClustersAndExposesEvidence() throws Exception {
        createSource("CRM", "CRM");
        createSource("BILLING", "Billing");

        String r1 = createRecord("CRM", "CRM-1", "Alicia", "NATIONAL_ID", "GLOBAL", "ID-1001");
        String r2 = createRecord("BILLING", "BILL-1", "A. Example", "NATIONAL_ID", "GLOBAL", "ID-1001");
        createRecord("CRM", "CRM-2", "Different", "NATIONAL_ID", "GLOBAL", "ID-2002");

        MvcResult recon = mockMvc.perform(post("/api/reconciliations"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.recordCount").value(3))
                .andExpect(jsonPath("$.matchedRecordCount").value(2))
                .andExpect(jsonPath("$.clusters", hasSize(2)))
                .andReturn();

        JsonNode body = objectMapper.readTree(recon.getResponse().getContentAsString());
        JsonNode matchedCluster = findClusterWithMemberCount(body.get("clusters"), 2);
        assertNotNull(matchedCluster);
        assertEquals("ID-1001", matchedCluster.get("evidence").get(0).get("referenceValue").asText());
        assertEquals("EXACT_VERIFIED_REFERENCE", matchedCluster.get("evidence").get(0).get("rule").asText());

        String clusterId = matchedCluster.get("clusterId").asText();
        mockMvc.perform(get("/api/clusters/" + clusterId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.members", hasSize(2)))
                .andExpect(jsonPath("$.evidence[0].referenceValue").value("ID-1001"));

        mockMvc.perform(get("/api/clusters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.runId").isNotEmpty());
    }

    @Test
    void returns404ForUnknownSource() throws Exception {
        mockMvc.perform(post("/api/sources/NOPE/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordJson("EXT-1", "Alice", "NATIONAL_ID", "GLOBAL", "ID-1")))
                .andExpect(status().isNotFound());
    }

    private void createSource(String code, String name) throws Exception {
        mockMvc.perform(post("/api/sources")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"sourceCode\":\"" + code + "\",\"name\":\"" + name + "\"}"))
                .andExpect(status().isCreated());
    }

    private String createRecord(String sourceCode, String externalId, String name, String type, String namespace, String value) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/sources/" + sourceCode + "/records")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recordJson(externalId, name, type, namespace, value)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asText();
    }

    private String recordJson(String externalId, String name, String type, String namespace, String value) {
        return """
                {
                  "externalIdentifier": "%s",
                  "displayName": "%s",
                  "attributes": {"segment":"test"},
                  "verifiedReferences": [
                    {"referenceType":"%s","namespace":"%s","value":"%s"}
                  ]
                }
                """.formatted(externalId, name, type, namespace, value);
    }

    private JsonNode findClusterWithMemberCount(JsonNode clusters, int count) {
        for (JsonNode cluster : clusters) {
            if (cluster.get("memberCount").asInt() == count) {
                return cluster;
            }
        }
        return null;
    }
}
