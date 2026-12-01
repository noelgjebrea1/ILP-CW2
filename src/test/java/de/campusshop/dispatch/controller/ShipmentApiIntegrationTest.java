package de.campusshop.dispatch.controller;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
    @Disabled("TODO: implement")
    void registerReadListAndDelete() {
        // TODO: POST /dispatch/manifests (201), then GET /shipments/{ref}, GET /shipments/{ref}/manifest,
        //       GET /carriers/{carrierId}/shipments and DELETE /shipments/{ref}; finally expect 404
    }

    @Test
    void invalidManifestsAreRejected() throws Exception {
        // TODO: missing carrier.carrierId, invalid contactEmail, empty parcels, weightKg <= 0 -> 400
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
            System.out.println(badManifest);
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
