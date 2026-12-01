package de.campusshop.dispatch.service;
import de.campusshop.dispatch.model.Tariff;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.assertThat;

class ChargeCalculatorTest {

    private final ChargeCalculator calculator = new ChargeCalculator();
    @Test
    void calculatesTariff1Charge() {
        Tariff tariff = new Tariff("TRF-1",
                "Standard",
                new BigDecimal("4.50"),
                new BigDecimal("1.20"),
                new BigDecimal("0.10")
        );
        BigDecimal weight = new BigDecimal("2.5");
        BigDecimal result = calculator.charge(tariff, weight);
        assertThat(result).isEqualByComparingTo("8.25");
    }

    @Test
    void calculatesTariff2Charge() {
        Tariff tariff = new Tariff("TRF-2",
                "Standard",
                new BigDecimal("6.00"),
                new BigDecimal("2.00"),
                new BigDecimal("0.15")
        );
        BigDecimal weight = new BigDecimal("0.8");
        BigDecimal result = calculator.charge(tariff, weight);
        assertThat(result).isEqualByComparingTo("8.74");
    }

    @Test
    void roundUp() {
        Tariff tariff = new Tariff("TRF-2",
                "Standard",
                new BigDecimal("0.00"),
                new BigDecimal("1.00"),
                new BigDecimal("0.00")
        );
        BigDecimal weight = new BigDecimal("0.245");
        BigDecimal result = calculator.charge(tariff, weight);
        assertThat(result).isEqualByComparingTo("0.25");
    }

    @Test
    void roundDown() {
        Tariff tariff = new Tariff("TRF-2",
                "Standard",
                new BigDecimal("0.00"),
                new BigDecimal("1.00"),
                new BigDecimal("0.00")
        );
        BigDecimal weight = new BigDecimal("0.241");
        BigDecimal result = calculator.charge(tariff, weight);
        assertThat(result).isEqualByComparingTo("0.24");
    }

}
