package com.clinic.cita_service;

import com.clinic.cita_service.domain.Cita;
import com.clinic.cita_service.domain.ExcepcionHorario;
import com.clinic.cita_service.domain.TipoCita;
import org.flywaydb.core.Flyway;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "CITAS_FLYWAY_DB_PORT", matches = "[0-9]{1,5}")
class CitaFlywayIntegrationTests {
    private final String user = "his_codex";
    private final String password = System.getenv("SPRING_DATASOURCE_PASSWORD");

    @Test
    void instalaDesdeCeroValidaHibernateYRepiteSinCambios() throws Exception {
        var url = url("his_codex_phase2_citas_clean");
        var flyway = flyway(url);
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(2);
        verificarEsquemaHibernate(url);
        assertThat(flyway.migrate().migrationsExecuted).isZero();
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
    }

    @Test
    void evolucionaElEsquemaHistoricoYConservaLaCita() throws Exception {
        var url = url("his_codex_phase2_citas_legacy");
        try (var conexion = DriverManager.getConnection(url, user, password);
             var sql = conexion.createStatement()) {
            ScriptUtils.executeSqlScript(conexion, new ClassPathResource("bd/V1__create_tables.sql"));
            sql.executeUpdate("INSERT INTO tipo_cita (id,nombre,duracion_default) VALUES (32,'Tipo sintético',30)");
            sql.executeUpdate("""
                    INSERT INTO cita (id,paciente_id,doctor_id,sede_id,fecha_cita,hora_cita,
                        duracion_minutos,tipo_cita_id,estado,motivo)
                    VALUES (71,12,8,2,'2026-01-15','09:30:00',30,32,'CONFIRMADA','Registro sintético')
                    """);
        }

        var flyway = flyway(url);
        flyway.baseline();
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        verificarEsquemaHibernate(url);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.migrate().migrationsExecuted).isZero();

        try (var conexion = DriverManager.getConnection(url, user, password);
             var sql = conexion.createStatement();
             var cita = sql.executeQuery("""
                     SELECT c.paciente_id,c.doctor_id,c.estado,t.nombre
                     FROM cita c JOIN tipo_cita t ON t.id=c.tipo_cita_id WHERE c.id=71
                     """)) {
            assertThat(cita.next()).isTrue();
            assertThat(cita.getLong("paciente_id")).isEqualTo(12L);
            assertThat(cita.getLong("doctor_id")).isEqualTo(8L);
            assertThat(cita.getString("estado")).isEqualTo("CONFIRMADA");
            assertThat(cita.getString("nombre")).isEqualTo("Tipo sintético");
        }
    }

    private String url(String database) {
        return "jdbc:mysql://127.0.0.1:" + System.getenv("CITAS_FLYWAY_DB_PORT")
                + "/" + database + "?sslMode=DISABLED&allowPublicKeyRetrieval=true";
    }

    private Flyway flyway(String url) {
        return Flyway.configure().dataSource(url, user, password).locations("classpath:bd").load();
    }

    private void verificarEsquemaHibernate(String url) {
        var registry = new StandardServiceRegistryBuilder()
                .applySetting("jakarta.persistence.jdbc.url", url)
                .applySetting("jakarta.persistence.jdbc.user", user)
                .applySetting("jakarta.persistence.jdbc.password", password)
                .applySetting("hibernate.hbm2ddl.auto", "validate")
                .applySetting("hibernate.physical_naming_strategy",
                        "org.hibernate.boot.model.naming.CamelCaseToUnderscoresNamingStrategy")
                .build();
        try (var ignored = new MetadataSources(registry)
                .addAnnotatedClass(Cita.class)
                .addAnnotatedClass(TipoCita.class)
                .addAnnotatedClass(ExcepcionHorario.class)
                .buildMetadata().buildSessionFactory()) {
            // Construir la fábrica ejecuta validate sobre las tres entidades.
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
