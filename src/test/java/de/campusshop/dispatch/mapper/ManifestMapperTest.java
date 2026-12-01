package de.campusshop.dispatch.mapper;

import de.campusshop.dispatch.dto.ParcelCharge;
import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.model.RatedParcel;
import de.campusshop.dispatch.model.Rating;
import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import java.math.BigDecimal;

class ManifestMapperTest {

    private final ManifestMapper mapper = new ManifestMapper();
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

}
