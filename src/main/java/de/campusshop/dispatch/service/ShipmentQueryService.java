package de.campusshop.dispatch.service;

import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.exception.ShipmentNotFoundException;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.repository.ManifestArchive;
import de.campusshop.dispatch.repository.ShipmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Read and delete operations on registered shipments. Unknown shipments end in
 * {@code ShipmentNotFoundException} (404).
 *
 * I have chosen a policy where deletion wipes a shipment index record
 * but retains the original archived manifest for future reference.
 */
@Service
public class ShipmentQueryService {

    private static final Logger log = LoggerFactory.getLogger(ShipmentQueryService.class);

    private final ShipmentRepository shipments;
    private final ManifestArchive archive;
    private final ManifestMapper mapper;

    public ShipmentQueryService(ShipmentRepository shipments, ManifestArchive archive, ManifestMapper mapper) {
        this.shipments = shipments;
        this.archive = archive;
        this.mapper = mapper;
    }

    /** Helper that unwraps optionals */
    private ShipmentItem requireItem(String shipmentRef) {
        Optional<ShipmentItem> item = shipments.get(shipmentRef);
        return item.orElseThrow(() -> new ShipmentNotFoundException(shipmentRef));
    }

    public ShipmentSummary find(String shipmentRef) {
        return mapper.toSummary(requireItem(shipmentRef));
    }

    /** Oldest dispatchDate first. */
    public List<ShipmentSummary> listByCarrier(String carrierId) {
        List<ShipmentItem> shipmentItems = shipments.listByCarrier(carrierId);
        return shipmentItems.stream()
                .map(mapper::toSummary)
                .toList();
    }

    /** The archived manifest bytes. */
    public byte[] manifest(String shipmentRef) {
        ShipmentItem item = requireItem(shipmentRef);
        Optional<byte[]> bytes = archive.fetch(item.manifestKey());
        return bytes.orElseThrow(() -> new ShipmentNotFoundException(shipmentRef));
    }

    /** Deletes registered shipment, but keeps raw s3 manifest. */
    public void delete(String shipmentRef) {
        ShipmentItem item = requireItem(shipmentRef);
        shipments.remove(shipmentRef);
        log.info("Deleted shipment {}, retained manifest {}", shipmentRef, item.manifestKey());
    }
}
