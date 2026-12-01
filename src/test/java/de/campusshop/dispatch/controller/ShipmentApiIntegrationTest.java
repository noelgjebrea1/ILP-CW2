package de.campusshop.dispatch.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Drives the whole API in-process with the {@code inmemory} profile (in-memory S3 and DynamoDB
 * replacements) and simulated tariffs, so no Docker is needed.
 */
@SpringBootTest(properties = "tariff-service.mode=simulation")
@ActiveProfiles("inmemory")
@AutoConfigureMockMvc
class ShipmentApiIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String sampleManifest() {
        return """
                {
                  "manifestNo": "%s",
                  "carrier": {
                    "carrierId": "9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b",
                    "name": "Campus Couriers",
                    "contactEmail": "ops@campus-couriers.example"
                  },
                  "dispatchDate": "2026-11-20",
                  "originWarehouse": "EDI-01",
                  "parcels": [
                    { "tariffCode": "TRF-1", "weightKg": 2.5 },
                    { "tariffCode": "TRF-2", "weightKg": 0.8 }
                  ],
                  "carrierInternalNotes": "Original manifest"
                }
        """.formatted(UUID.randomUUID());
    }

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void registerReadListAndDelete() throws Exception {
        String manifest = sampleManifest();

        MvcResult postRequest = mvc.perform(post("/dispatch/manifests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manifest)
                )
                .andExpect(status().isCreated())
                .andReturn();

        String response = postRequest.getResponse().getContentAsString();
        JsonNode node = objectMapper.readTree(response);
        String shipmentRef = node.get("shipmentRef").asText();
        String carrierId = node.get("carrierId").asText();
        String manifestKey = node.get("manifestKey").asText();

        mvc.perform(get("/shipments/{ref}", shipmentRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.shipmentRef").value(shipmentRef))
                .andExpect(jsonPath("$.carrierId").value(carrierId))
                .andExpect(jsonPath("$.manifestKey").value(manifestKey))
                .andExpect(jsonPath("$.parcelCount").value(2))
                .andExpect(jsonPath("$.totalCharge").value(16.99))
                .andExpect(jsonPath("$.state").value("REGISTERED"));

        mvc.perform(get("/shipments/{ref}/manifest", shipmentRef))
                .andExpect(status().isOk())
                .andExpect(content().string(manifest));

        mvc.perform(get("/carriers/{id}/shipments", carrierId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].shipmentRef", hasItem(shipmentRef)));

        mvc.perform(delete("/shipments/{ref}", shipmentRef))
                .andExpect(status().isAccepted());

        mvc.perform(get("/shipments/{ref}", shipmentRef))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.errorCode").value("SHIPMENT_NOT_FOUND"));

    }

    @Test
    void invalidManifestsAreRejected() throws Exception {
        
        String missingCarrierId = sampleManifest()
                .replace("\"carrierId\": \"9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b\",", "");
        String emptyCarrierId = sampleManifest()
                .replace("9c8b7a65-4d3e-4f21-9a0b-1c2d3e4f5a6b", "");
        String invalidEmail = sampleManifest()
                .replace("ops@campus-couriers.example", "campus-couriers.example");
        String emptyParcels = sampleManifest()
                .replaceAll("\"parcels\"\\s*:\\s*\\[[^\\]]*\\]", "\"parcels\": []");
        String zeroWeight = sampleManifest()
                .replace("2.5", "0");
        String negativeWeight = sampleManifest()
                .replace("2.5", "-1");

        List<String> badManifests = List.of(
                missingCarrierId, emptyCarrierId, invalidEmail,
                emptyParcels, zeroWeight, negativeWeight
        );

        for (String badManifest : badManifests) {
            mvc.perform(post("/dispatch/manifests")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(badManifest)
            )
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errorCode")
                    .value("VALIDATION_FAILED"));
        }
    }

    @Test
    void duplicateManifestIsAConflict() throws Exception {
        String manifest = sampleManifest();

        mvc.perform(post("/dispatch/manifests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(manifest)
        )
        .andExpect(status().isCreated());

        mvc.perform(post("/dispatch/manifests")
                .contentType(MediaType.APPLICATION_JSON)
                .content(manifest)
        )
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.errorCode")
                .value("DUPLICATE_MANIFEST"));
    }

}
