package com.pluralsight.dealership;

import static org.assertj.core.api.Assertions.assertThat;

import com.pluralsight.dealership.repository.DealershipRepository;
import com.pluralsight.dealership.repository.VehicleRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;

/**
 * Loads database/car_dealership.sql into H2 (MySQL mode) and starts the app on it with
 * {@code ddl-auto=validate}, as it runs against MySQL: the script and the entities must agree.
 */
class DatabaseScriptTest {
    private static final String URL = "jdbc:h2:mem:script;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE";

    @Test
    void theScriptMatchesTheEntities() throws Exception {
        String script = Files.readString(Path.of("database", "car_dealership.sql"));

        try (Connection connection = DriverManager.getConnection(URL, "sa", "");
                Statement statement = connection.createStatement()) {
            for (String sql : script.replaceAll("(?m)^--.*$", "").split(";")) {
                // H2 has no DROP/CREATE DATABASE or USE: the in-memory database stands in for car_dealership.
                if (!sql.isBlank() && !sql.strip().matches("(?is)(DROP DATABASE|CREATE DATABASE|USE)\\b.*")) {
                    statement.execute(sql);
                }
            }

            try (ConfigurableApplicationContext context = new SpringApplicationBuilder(DealershipApiApplication.class)
                    .web(WebApplicationType.NONE)
                    .run(
                            "--spring.datasource.url=" + URL,
                            "--spring.datasource.username=sa",
                            "--spring.datasource.password=",
                            "--spring.jpa.hibernate.ddl-auto=validate")) {
                assertThat(context.getBean(VehicleRepository.class).count()).isEqualTo(12);
                assertThat(context.getBean(DealershipRepository.class).findAll())
                        .singleElement()
                        .satisfies(d -> assertThat(d.getName()).isEqualTo("D & B Used Cars"));
            }
        }
    }
}
