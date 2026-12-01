package de.campusshop.dispatch.mapper;

import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.ShipmentRecord;
import de.campusshop.dispatch.dto.ShipmentSummary;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

class ManifestMapperTest {

    private final ManifestMapper mapper = new ManifestMapper();

    private ShipmentItem sampleItem(BigDecimal totalCharge) {
        return new ShipmentItem(
                "ref-1",
                "manifest-1",
                "carrier-1",
                LocalDate.parse("2026-11-20"),
                Instant.parse("2026-11-20T09:15:00Z"),
                ShipmentState.REGISTERED,
                2,
                totalCharge,
                "manifests/carrier-1/ref-1.json"
        );
    }

    private List<RatedParcel> getRatedParcels() {
        Tariff tariff1 = new Tariff(
                "TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10")
        );
        Tariff tariff2 = new Tariff(
                "TRF-2",
                "Express",
                new BigDecimal("6.00"),
                new BigDecimal("2.00"),
                new BigDecimal("0.15")
        );

        RatedParcel parcel1 = new RatedParcel(
                1,
                "TRF-1",
                new BigDecimal("2.5"),
                tariff1,
                new BigDecimal("8.25")
        );
        RatedParcel parcel2 = new RatedParcel(
                2,
                "TRF-2",
                new BigDecimal("0.8"),
                tariff2,
                new BigDecimal("8.74")
        );

        return List.of(parcel1, parcel2);
    }

    private List<RatedParcel> getUnratedParcels() {
        RatedParcel parcel1 = new RatedParcel(
                1,
                "TRF-1",
                new BigDecimal("2.5"),
                null,
                null
        );
        RatedParcel parcel2 = new RatedParcel(
                2,
                "TRF-2",
                new BigDecimal("0.8"),
                null,
                null
        );
        return List.of(parcel1, parcel2);
    }

    @Test
    void mapsTariffResponseToTariff() {
        TariffResponse response = new TariffResponse(
                "TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10"),
                2);
        Tariff tariff = mapper.toTariff(response);
        assertThat(tariff.code()).isEqualTo("TRF-1");
        assertThat(tariff.serviceName()).isEqualTo("Standard");
        assertThat(tariff.baseFee()).isEqualByComparingTo("4.50");
        assertThat(tariff.pricePerKg()).isEqualByComparingTo("1.20");
        assertThat(tariff.fuelSurchargeRate()).isEqualByComparingTo("0.10");
    }

    @Test
    void toParcelChargeRated() {
        Tariff tariff = new Tariff(
                "TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10")
        );
        RatedParcel parcel = new RatedParcel(
                1,
                "TRF-1",
                new BigDecimal("2.5"),
                tariff,
                new BigDecimal("8.25")
        );
        ParcelCharge result = mapper.toParcelCharge(parcel);

        assertThat(result.parcelNo()).isEqualTo(1);
        assertThat(result.tariffCode()).isEqualTo("TRF-1");
        assertThat(result.serviceName()).isEqualTo("Standard");
        assertThat(result.baseFee()).isEqualByComparingTo("4.50");
        assertThat(result.pricePerKg()).isEqualByComparingTo("1.20");
        assertThat(result.fuelSurchargeRate()).isEqualByComparingTo("0.10");
        assertThat(result.charge()).isEqualByComparingTo("8.25");
        assertThat(result.weightKg()).isEqualByComparingTo("2.5");
        assertThat(result.rating()).isEqualTo(Rating.RATED);
    }

    @Test
    void toUnratedParcelWithNullTariffFields() {
        RatedParcel parcel = new RatedParcel(
                2,
                "TRF-350",
                new BigDecimal("1.0"),
                null,
                null
        );
        ParcelCharge result = mapper.toParcelCharge(parcel);

        assertThat(result.parcelNo()).isEqualTo(2);
        assertThat(result.tariffCode()).isEqualTo("TRF-350");
        assertThat(result.serviceName()).isNull();
        assertThat(result.baseFee()).isNull();
        assertThat(result.pricePerKg()).isNull();
        assertThat(result.fuelSurchargeRate()).isNull();
        assertThat(result.charge()).isNull();
        assertThat(result.weightKg()).isEqualByComparingTo("1.0");
        assertThat(result.rating()).isEqualTo(Rating.UNRATED);
    }

    @Test
    void toSummaryTest() {
        ShipmentItem item = sampleItem(new BigDecimal("16.99"));
        ShipmentSummary summary = mapper.toSummary(item);

        assertThat(summary.shipmentRef()).isEqualTo("ref-1");
        assertThat(summary.manifestNo()).isEqualTo("manifest-1");
        assertThat(summary.carrierId()).isEqualTo("carrier-1");
        assertThat(summary.dispatchDate()).isEqualTo(LocalDate.parse("2026-11-20"));
        assertThat(summary.registeredAt()).isEqualTo(Instant.parse("2026-11-20T09:15:00Z"));
        assertThat(summary.state()).isEqualTo(ShipmentState.REGISTERED);
        assertThat(summary.parcelCount()).isEqualTo(2);
        assertThat(summary.totalCharge()).isEqualByComparingTo("16.99");
        assertThat(summary.manifestKey()).isEqualTo("manifests/carrier-1/ref-1.json");
    }

    @Test
    void toRecordWithRatedParcels() {
        ShipmentItem item = sampleItem(new BigDecimal("16.99"));
        List<RatedParcel> parcels = getRatedParcels();
        ShipmentRecord record = mapper.toRecord(item, parcels);

        assertThat(record.parcels()).hasSize(2);
        assertThat(record.shipmentRef()).isEqualTo("ref-1");
        assertThat(record.manifestNo()).isEqualTo("manifest-1");
        assertThat(record.carrierId()).isEqualTo("carrier-1");
        assertThat(record.parcelCount()).isEqualTo(2);
        assertThat(record.totalCharge()).isEqualByComparingTo("16.99");

        assertThat(record.parcels().getFirst().parcelNo()).isEqualTo(1);
        assertThat(record.parcels().getFirst().tariffCode()).isEqualTo("TRF-1");
        assertThat(record.parcels().getFirst().charge()).isEqualByComparingTo("8.25");
        assertThat(record.parcels().getFirst().rating()).isEqualTo(Rating.RATED);

        assertThat(record.parcels().get(1).parcelNo()).isEqualTo(2);
        assertThat(record.parcels().get(1).tariffCode()).isEqualTo("TRF-2");
        assertThat(record.parcels().get(1).charge()).isEqualByComparingTo("8.74");
        assertThat(record.parcels().get(1).rating()).isEqualTo(Rating.RATED);

        assertThat(record.dispatchDate()).isEqualTo(LocalDate.parse("2026-11-20"));
        assertThat(record.registeredAt()).isEqualTo(Instant.parse("2026-11-20T09:15:00Z"));
        assertThat(record.state()).isEqualTo(ShipmentState.REGISTERED);
        assertThat(record.manifestKey()).isEqualTo("manifests/carrier-1/ref-1.json");
    }

    @Test
    void toRecordWithUnratedParcels() {
        ShipmentItem item = sampleItem(new BigDecimal("0.00"));
        List<RatedParcel> parcels = getUnratedParcels();
        ShipmentRecord record = mapper.toRecord(item, parcels);

        assertThat(record.parcels()).hasSize(2);
        assertThat(record.shipmentRef()).isEqualTo("ref-1");
        assertThat(record.manifestNo()).isEqualTo("manifest-1");
        assertThat(record.carrierId()).isEqualTo("carrier-1");
        assertThat(record.parcelCount()).isEqualTo(2);
        assertThat(record.totalCharge()).isEqualByComparingTo("0.00");

        assertThat(record.parcels().getFirst().parcelNo()).isEqualTo(1);
        assertThat(record.parcels().getFirst().tariffCode()).isEqualTo("TRF-1");
        assertThat(record.parcels().getFirst().charge()).isNull();
        assertThat(record.parcels().getFirst().rating()).isEqualTo(Rating.UNRATED);

        assertThat(record.parcels().get(1).parcelNo()).isEqualTo(2);
        assertThat(record.parcels().get(1).tariffCode()).isEqualTo("TRF-2");
        assertThat(record.parcels().get(1).charge()).isNull();
        assertThat(record.parcels().get(1).rating()).isEqualTo(Rating.UNRATED);

        assertThat(record.dispatchDate()).isEqualTo(LocalDate.parse("2026-11-20"));
        assertThat(record.registeredAt()).isEqualTo(Instant.parse("2026-11-20T09:15:00Z"));
        assertThat(record.state()).isEqualTo(ShipmentState.REGISTERED);
        assertThat(record.manifestKey()).isEqualTo("manifests/carrier-1/ref-1.json");
    }

}
