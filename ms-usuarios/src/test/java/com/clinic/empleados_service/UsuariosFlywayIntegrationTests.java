package com.clinic.empleados_service;

import com.clinic.empleados_service.domain.Doctor;
import com.clinic.empleados_service.domain.Disponibilidad;
import com.clinic.empleados_service.domain.Especialidad;
import com.clinic.empleados_service.domain.Turno;
import org.flywaydb.core.Flyway;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "HIS_PHASE3_DB_PORT", matches = "[0-9]{1,5}")
class UsuariosFlywayIntegrationTests {
    private static final String USUARIO = "his_codex";
    private final String password = System.getenv("SPRING_DATASOURCE_PASSWORD");

    @Test
    void instalaYValidaElEsquemaLimpio() {
        var jdbc = url("his_codex_phase3_usuarios_clean");
        var flyway = flyway(jdbc);
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        validarHibernate(jdbc);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
    }

    @Test
    void ampliaElEsquemaHistoricoSinAlterarLaReferenciaDelMedico() throws Exception {
        var jdbc = url("his_codex_phase3_usuarios_legacy");
        try (var connection = DriverManager.getConnection(jdbc, USUARIO, password);
             var sql = connection.createStatement()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/V1__create_tables.sql"));
            sql.executeUpdate("INSERT INTO especialidad VALUES (7,'Especialidad sintética',NULL,'TEST')");
            sql.executeUpdate("INSERT INTO turno VALUES (8,'2026-01-10','Sede sintética','DISPONIBLE')");
            sql.executeUpdate("INSERT INTO doctor VALUES (71,'Profesional de prueba','TEST-71',7,8)");
        }

        var flyway = flyway(jdbc);
        flyway.baseline();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        validarHibernate(jdbc);

        try (var connection = DriverManager.getConnection(jdbc, USUARIO, password);
             var sql = connection.createStatement()) {
            try (var rows = sql.executeQuery("SELECT id_especialidad,id_turno FROM doctor WHERE id=71")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getLong("id_especialidad")).isEqualTo(7L);
                assertThat(rows.getLong("id_turno")).isEqualTo(8L);
            }
            try (var rows = sql.executeQuery("SELECT COUNT(*) FROM disponibilidad")) {
                assertThat(rows.next()).isTrue();
                assertThat(rows.getLong(1)).isZero();
            }
            assertThat(sql.executeUpdate("""
                    INSERT INTO disponibilidad (doctor_id,dia_semana,hora_inicio,hora_fin)
                    VALUES (71,'MONDAY','08:00:00','12:00:00')
                    """)).isEqualTo(1);
        }
        assertThat(flyway.migrate().migrationsExecuted).isZero();
    }

    private String url(String database) {
        return "jdbc:mysql://127.0.0.1:" + System.getenv("HIS_PHASE3_DB_PORT")
                + "/" + database + "?sslMode=DISABLED&allowPublicKeyRetrieval=true";
    }

    private Flyway flyway(String jdbc) {
        return Flyway.configure()
                .dataSource(jdbc, USUARIO, password)
                .locations("classpath:db")
                .baselineOnMigrate(false)
                .load();
    }

    private void validarHibernate(String jdbc) {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("jakarta.persistence.jdbc.url", jdbc)
                .applySetting("jakarta.persistence.jdbc.user", USUARIO)
                .applySetting("jakarta.persistence.jdbc.password", password)
                .applySetting("hibernate.hbm2ddl.auto", "validate")
                .applySetting("hibernate.physical_naming_strategy",
                        "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy")
                .build();
        try (var ignored = new MetadataSources(registry)
            .addAnnotatedClass(Doctor.class)
                .addAnnotatedClass(Disponibilidad.class)
                .addAnnotatedClass(Especialidad.class)
                .addAnnotatedClass(Turno.class)
                .buildMetadata().buildSessionFactory()) {
            // La inicialización de Hibernate ejecuta validate.
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
