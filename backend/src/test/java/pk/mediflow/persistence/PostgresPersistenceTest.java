package pk.mediflow.persistence;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import javax.sql.DataSource;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import pk.mediflow.MediFlowApplication;
import pk.mediflow.auth.*;
import pk.mediflow.demo.DemoController;
import pk.mediflow.inventory.*;
import pk.mediflow.medicines.*;
import pk.mediflow.sales.*;
import static org.assertj.core.api.Assertions.*;

/** Real PostgreSQL, isolated generated schema; never writes or clears the application's public schema. */
@EnabledIfSystemProperty(named = "pharmacy.db.integration", matches = "true")
@ActiveProfiles({"medicine-demo", "database-it"})
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class PostgresPersistenceTest {
    private static final String SCHEMA = "pharmacy_it_" + UUID.randomUUID().toString().replace("-", "");
    @DynamicPropertySource
    static void schema(DynamicPropertyRegistry properties) {
        properties.add("spring.flyway.schemas", () -> SCHEMA);
        properties.add("spring.flyway.default-schema", () -> SCHEMA);
        properties.add("spring.jpa.properties.hibernate.default_schema", () -> SCHEMA);
    }
    @Autowired AuthService auth;
    @Autowired MedicineService medicines;
    @Autowired StockService stock;
    @Autowired SaleService sales;
    @Autowired WorkUnit work;
    @Autowired DemoController demo;
    @Autowired DataSource dataSource;

    @Test
    void persistsAcrossApplicationContextsRollsBackAndPreventsOverselling() throws Exception {
        auth.signup(new SignupRequest("Persistence Test", "persistence@example.test", "12345-1234567-1", "Testing123!", "Testing123!"));
        UUID medicine = medicines.create(new MedicineRequest("Persistent Medicine", "Generic", "500mg", "Tablet", "Test")).id();
        stock.add(new StockEntryRequest(medicine, "EARLY", LocalDate.of(2098, 12, 31), 5L, BigDecimal.ONE, new BigDecimal("3.00"), "Test"));
        stock.add(new StockEntryRequest(medicine, "LATE", LocalDate.of(2099, 12, 31), 10L, BigDecimal.ONE, new BigDecimal("5.00"), "Test"));
        CheckoutRequest checkout = new CheckoutRequest(UUID.randomUUID(), List.of(new CheckoutRequest.Item(medicine, 7L)), new BigDecimal("100"));
        Sale receipt = sales.checkout(checkout);
        assertThat(receipt.total()).isEqualByComparingTo("25.00");
        assertThat(stock.summary(medicine).totalQuantity()).isEqualTo(8);
        long movements = stock.movements(medicine).size();

        assertThatThrownBy(() -> work.write(() -> {
            sales.checkout(new CheckoutRequest(UUID.randomUUID(), List.of(new CheckoutRequest.Item(medicine, 1L)), new BigDecimal("100")));
            throw new IllegalStateException("Forced failure after stock and sale writes");
        })).hasMessageContaining("Forced failure");
        assertThat(stock.summary(medicine).totalQuantity()).isEqualTo(8);
        assertThat(stock.movements(medicine)).hasSize((int) movements);
        assertThat(sales.list(null, null)).hasSize(1);
        demo.seed();
        int catalogSize = medicines.list("", null, 0, 100).content().size();

        // A fresh application context has new services, repositories and connection pool.
        // It must recover the same account, stock, receipt and idempotency record from PostgreSQL.
        try (var reopened = new SpringApplicationBuilder(MediFlowApplication.class).run(
                "--spring.profiles.active=medicine-demo,database-it", "--server.port=0",
                "--spring.flyway.schemas=" + SCHEMA, "--spring.flyway.default-schema=" + SCHEMA,
                "--spring.jpa.properties.hibernate.default_schema=" + SCHEMA)) {
            assertThat(reopened.getBean(AuthService.class).login(new LoginRequest("persistence@example.test", "Testing123!"))).isNotNull();
            var recoveredSales = reopened.getBean(SaleService.class);
            var recoveredStock = reopened.getBean(StockService.class);
            assertThat(recoveredSales.get(receipt.id()).total()).isEqualByComparingTo("25.00");
            assertThat(recoveredSales.checkout(checkout).id()).isEqualTo(receipt.id());
            assertThat(recoveredStock.summary(medicine).totalQuantity()).isEqualTo(8);
            reopened.getBean(DemoController.class).seed();
            assertThat(reopened.getBean(MedicineService.class).list("", null, 0, 100).content()).hasSize(catalogSize);

            try (var executor = Executors.newFixedThreadPool(2)) {
                List<Callable<Boolean>> attempts = List.of(() -> sellSix(sales, medicine), () -> sellSix(recoveredSales, medicine));
                long succeeded = 0;
                for (var result : executor.invokeAll(attempts)) if (result.get()) succeeded++;
                assertThat(succeeded).isEqualTo(1);
            }
            assertThat(recoveredStock.summary(medicine).totalQuantity()).isEqualTo(2);
            assertThat(recoveredSales.list(null, null)).hasSize(2);
        }
    }

    private boolean sellSix(SaleService service, UUID medicine) {
        try {
            service.checkout(new CheckoutRequest(UUID.randomUUID(), List.of(new CheckoutRequest.Item(medicine, 6L)), new BigDecimal("100")));
            return true;
        } catch (org.springframework.web.server.ResponseStatusException exception) {
            assertThat(exception.getReason()).contains("Insufficient");
            return false;
        }
    }

    @AfterAll
    void removeOnlyGeneratedTestSchema() {
        if (!SCHEMA.matches("pharmacy_it_[a-f0-9]{32}")) throw new IllegalStateException("Unsafe test schema name");
        new JdbcTemplate(dataSource).execute("DROP SCHEMA \"" + SCHEMA + "\" CASCADE");
    }
}
