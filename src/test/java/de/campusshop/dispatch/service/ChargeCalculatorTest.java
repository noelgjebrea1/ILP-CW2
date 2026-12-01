package de.campusshop.dispatch.service;

import de.campusshop.dispatch.dto.TariffResponse;
import de.campusshop.dispatch.mapper.ManifestMapper;
import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorTest {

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
}
