package com.pluralsight.dealership.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.pluralsight.dealership.dto.ContractSummary;
import com.pluralsight.dealership.dto.LeaseContractRequest;
import com.pluralsight.dealership.dto.SalesContractRequest;
import com.pluralsight.dealership.model.LeaseContract;
import com.pluralsight.dealership.model.SalesContract;
import com.pluralsight.dealership.model.Vehicle;
import com.pluralsight.dealership.model.VehicleType;
import com.pluralsight.dealership.repository.VehicleRepository;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.web.server.ResponseStatusException;

@DataJpaTest
@Import({ContractsService.class, VehiclesService.class, ContractsServiceTest.FixedClock.class})
class ContractsServiceTest {
    @TestConfiguration
    static class FixedClock {
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Autowired
    private ContractsService contracts;

    @Autowired
    private VehiclesService vehiclesService;

    @Autowired
    private VehicleRepository vehicles;

    @BeforeEach
    void stockTheLot() {
        vehicles.save(new Vehicle("OLD", 1993, "Ford", "Explorer", VehicleType.SUV, "Red", 525123, new BigDecimal("995.00")));
        vehicles.save(new Vehicle("NEW", 2024, "Chevrolet", "Silverado", VehicleType.TRUCK, "Black", 2750,
                new BigDecimal("31995.00")));
    }

    @Test
    void aSaleIsPricedDatedTodayAndTakesTheVehicleOffTheLot() {
        SalesContract sale = contracts.sell(new SalesContractRequest("OLD", null, "Dana Wyatt", "dana@example.com", false, List.of()));

        assertThat(sale.getId()).isNotNull();
        assertThat(sale.getContractDate()).isEqualTo(LocalDate.of(2026, 6, 15));
        assertThat(sale.getTotalPrice()).isEqualByComparingTo("1439.75");
        assertThat(vehicles.findById("OLD").orElseThrow().isSold()).isTrue();
        assertThat(contracts.getSale(sale.getId()).getCustomerName()).isEqualTo("Dana Wyatt");
    }

    @Test
    void aVehicleCannotBeSoldTwice() {
        contracts.sell(new SalesContractRequest("OLD", null, "Dana Wyatt", "dana@example.com", false, List.of()));

        assertThatThrownBy(() -> contracts.sell(
                        new SalesContractRequest("OLD", null, "Sam Lee", "sam@example.com", true, List.of())))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("already sold");
    }

    @Test
    void aVehicleOnAContractCannotBeDeleted() {
        contracts.sell(new SalesContractRequest("OLD", null, "Dana Wyatt", "dana@example.com", false, List.of()));

        assertThatThrownBy(() -> vehiclesService.delete("OLD"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("on a contract");
    }

    @Test
    void aLeaseIsPricedFromTheVehiclePrice() {
        LeaseContract lease = contracts.lease(new LeaseContractRequest("NEW", null, "Zach Westly", "zach@example.com"));

        assertThat(lease.getMonthlyPayment()).isEqualByComparingTo("538.43");
        assertThat(vehicles.findById("NEW").orElseThrow().isSold()).isTrue();
    }

    @Test
    void theLeaseAgeRuleUsesTheContractDate() {
        assertThatThrownBy(() -> contracts.lease(new LeaseContractRequest(
                        "NEW", LocalDate.of(2028, 1, 2), "Zach Westly", "zach@example.com")))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("cannot be leased");

        assertThat(vehicles.findById("NEW").orElseThrow().isSold()).isFalse();
    }

    @Test
    void addOnsAreTaxedWithTheVehicleAndKeptOnTheContract() {
        SalesContract sale = contracts.sell(new SalesContractRequest(
                "OLD", null, "Dana Wyatt", "dana@example.com", false, List.of("nitrogen tires", "Wheel locks")));

        // 995 + 220 + 85 = 1300 taxable; 65.00 tax; + 100 + 295
        assertThat(sale.getSalesTax()).isEqualByComparingTo("65.00");
        assertThat(sale.getTotalPrice()).isEqualByComparingTo("1760.00");
        assertThat(contracts.getSale(sale.getId()).getAddOns())
                .extracting(addOn -> addOn.getName())
                .containsExactly("Nitrogen tires", "Wheel locks");
    }

    @Test
    void anUnknownAddOnIsRefused() {
        assertThatThrownBy(() -> contracts.sell(new SalesContractRequest(
                        "OLD", null, "Dana Wyatt", "dana@example.com", false, List.of("Rocket booster"))))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("not an add-on");

        assertThat(vehicles.findById("OLD").orElseThrow().isSold()).isFalse();
    }

    @Test
    void aQuoteIsPricedButNotRecorded() {
        SalesContract quote = contracts.quoteSale(
                new SalesContractRequest("OLD", null, "Dana Wyatt", "dana@example.com", false, List.of()));

        assertThat(quote.getId()).isNull();
        assertThat(quote.getTotalPrice()).isEqualByComparingTo("1439.75");
        assertThat(vehicles.findById("OLD").orElseThrow().isSold()).isFalse();
        assertThat(contracts.all(null)).isEmpty();
    }

    @Test
    void contractsListSalesAndLeasesOldestFirstAndCanKeepTheLastFew() {
        contracts.lease(new LeaseContractRequest("NEW", LocalDate.of(2026, 3, 1), "Zach Westly", "zach@example.com"));
        contracts.sell(new SalesContractRequest(
                "OLD", LocalDate.of(2026, 1, 5), "Dana Wyatt", "dana@example.com", false, List.of()));

        assertThat(contracts.all(null)).extracting(ContractSummary::type).containsExactly("SALE", "LEASE");
        assertThat(contracts.all(1)).extracting(ContractSummary::customerName).containsExactly("Zach Westly");
    }

    @Test
    void contractsOnTheSameDateKeepTheOrderTheyWereWrittenIn() {
        LocalDate day = LocalDate.of(2026, 3, 1);
        contracts.sell(new SalesContractRequest("OLD", day, "Dana Wyatt", "dana@example.com", false, List.of()));
        contracts.lease(new LeaseContractRequest("NEW", day, "Zach Westly", "zach@example.com"));

        assertThat(contracts.all(null)).extracting(ContractSummary::type).containsExactly("SALE", "LEASE");
    }
}
