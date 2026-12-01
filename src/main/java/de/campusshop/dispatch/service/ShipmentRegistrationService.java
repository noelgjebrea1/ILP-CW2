package de.campusshop.dispatch.service;

import de.campusshop.dispatch.client.TariffClient;
import de.campusshop.dispatch.dto.DispatchManifest;
import de.campusshop.dispatch.dto.ParcelDto;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import de.campusshop.dispatch.model.Tariff;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Registers a validated manifest. Dependencies are wired for you through constructor injection.
 *
 * Duplicate check, archive in S3, price every parcel, index in DynamoDB,
 * and remove the archived object again if the DynamoDB write fails.
 */
@Service
public class ShipmentRegistrationService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentRegistrationService.class);

    private final ShipmentRepository shipments;
    private final ManifestArchive archive;
    private final TariffClient tariffClient;
    private final ChargeCalculator calculator;
    private final ManifestMapper mapper;
    private final Clock clock;

    public ShipmentRegistrationService(ShipmentRepository shipments, ManifestArchive archive, TariffClient tariffClient,
                                       ChargeCalculator calculator, ManifestMapper mapper, Clock clock) {
        this.shipments = shipments;
        this.archive = archive;
        this.tariffClient = tariffClient;
        this.calculator = calculator;
        this.mapper = mapper;
        this.clock = clock;
    }

    /**
     * @param manifest    the parsed and validated manifest
     * @param rawManifest the request body exactly as received; this is what goes to S3
     */
    public ShipmentRecord register(DispatchManifest manifest, byte[] rawManifest) {

        if (shipments.manifestExists(manifest.manifestNo())) {
            throw new DuplicateManifestException(manifest.manifestNo());
        }
        String shipmentRef = UUID.randomUUID().toString();
        String key = "manifests/" + manifest.carrier().carrierId() + "/" + shipmentRef + ".json";
        archive.archive(key, rawManifest);

        try {
            List<RatedParcel> ratedParcels = new ArrayList<>();
            int size = manifest.parcels().size();

            for (int i = 0; i < size; i++) {

                ParcelDto parcel = manifest.parcels().get(i);
                String code = parcel.tariffCode();
                Tariff tariff = tariffClient.findTariff(code).orElse(null);
                BigDecimal charge = (tariff == null) ? null :
                        calculator.charge(tariff, parcel.weightKg());

                RatedParcel ratedParcel = new RatedParcel(
                        i + 1,
                        parcel.tariffCode(),
                        parcel.weightKg(),
                        tariff,
                        charge
                );
                ratedParcels.add(ratedParcel);
            }

            BigDecimal sum = BigDecimal.ZERO;
            for (RatedParcel ratedParcel : ratedParcels) {
                if (ratedParcel.tariff() != null)
                    sum = sum.add(ratedParcel.charge());
                else log.warn("Unpriced parcel with tariff code {} in shipment {}!", ratedParcel.tariffCode(), shipmentRef);
            }

            ShipmentItem item = new ShipmentItem(
                    shipmentRef,
                    manifest.manifestNo(),
                    manifest.carrier().carrierId(),
                    manifest.dispatchDate(),
                    Instant.now(clock).truncatedTo(ChronoUnit.SECONDS),
                    ShipmentState.REGISTERED,
                    ratedParcels.size(),
                    sum,
                    key
            );
            shipments.put(item);
            log.info("Registered item {} from manifest {}", shipmentRef, manifest.manifestNo());
            return mapper.toRecord(item, ratedParcels);

        } catch (RuntimeException e) {

            try {
                archive.remove(key);
            } catch (Exception f) {
                log.error("Could not remove manifest {}", key, f);
            }

            log.error("Could not register item in shipment {}", shipmentRef, e);
            log.info("Removed manifest {}", key);
            throw e;
        }
    }
}