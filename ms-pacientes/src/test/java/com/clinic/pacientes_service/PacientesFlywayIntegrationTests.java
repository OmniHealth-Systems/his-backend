package com.clinic.pacientes_service;

import com.clinic.pacientes_service.domain.Paciente;
import com.clinic.pacientes_service.domain.Direccion;
import com.clinic.pacientes_service.domain.Aseguradora;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.DriverManager;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@EnabledIfEnvironmentVariable(named = "HIS_PHASE3_DB_PORT", matches = "[0-9]{1,5}")
class PacientesFlywayIntegrationTests {
    private static final String USUARIO = "his_codex";
    private final String password = System.getenv("SPRING_DATASOURCE_PASSWORD");

    @Test
    void instalaYValidaElEsquemaLimpio() {
        var jdbc = url("his_codex_phase3_pacientes_clean");
        var flyway = flyway(jdbc);
        assertThat(flyway.migrate().migrationsExecuted).isEqualTo(1);
        validarHibernate(jdbc);
        assertThat(flyway.validateWithResult().validationSuccessful).isTrue();
        assertThat(flyway.migrate().migrationsExecuted).isZero();
    }

    @Test
    void bloqueaLaBaseHistoricaSinAlterarSeguroNiEstadoCivil() throws Exception {
        var jdbc = url("his_codex_phase3_pacientes_legacy");
        try (var connection = DriverManager.getConnection(jdbc, USUARIO, password);
             var sql = connection.createStatement()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/V1__create_tables.sql"));
            sql.executeUpdate("INSERT INTO direccion VALUES (21, 'Departamento', 'Ciudad', 'Provincia')");
            sql.executeUpdate("""
                    INSERT INTO seguro_medico (id,nombre,tipo_seguro,descripcion,cobertura)
                    VALUES (32,'Seguro histórico','CONVENIO','Prueba','Cobertura de prueba')
                    """);
            sql.executeUpdate("""
                    INSERT INTO paciente (id,nombre,apellidos,email,fecha_nacimiento,sexo,estado_civil,
                        telefono,nacionalidad,id_direccion,tipo_documento,dni,contacto_emergencia,id_seguro_medico)
                    VALUES (71,'Nombre','Sintético','paciente@example.invalid','2000-01-01','FEMENINO',
                        'CONCUBINATO','000000000','Prueba',21,'DNI','00000071','000000001',32)
                    """);
        }
        assertThatThrownBy(() -> flyway(jdbc).migrate()).isInstanceOf(FlywayException.class).hasMessageContaining("non-empty");

        try (var connection = DriverManager.getConnection(jdbc, USUARIO, password);
             var sql = connection.createStatement();
             var rows = sql.executeQuery("""
                     SELECT p.estado_civil,p.id_seguro_medico,s.cobertura
                     FROM paciente p JOIN seguro_medico s ON s.id=p.id_seguro_medico WHERE p.id=71
                     """)) {
            assertThat(rows.next()).isTrue();
            assertThat(rows.getString("estado_civil")).isEqualTo("CONCUBINATO");
            assertThat(rows.getLong("id_seguro_medico")).isEqualTo(32L);
            assertThat(rows.getString("cobertura")).isEqualTo("Cobertura de prueba");
        }
    }

    private String url(String database) {
        return "jdbc:mysql://127.0.0.1:" + System.getenv("HIS_PHASE3_DB_PORT")
                + "/" + database + "?sslMode=DISABLED&allowPublicKeyRetrieval=true";
    }

    private Flyway flyway(String jdbc) {
        return Flyway.configure()
                .dataSource(jdbc, USUARIO, password)
                .locations("classpath:db/pacientes-current")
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
            .addAnnotatedClass(Paciente.class)
                .addAnnotatedClass(Direccion.class)
                .addAnnotatedClass(Aseguradora.class)
                .buildMetadata().buildSessionFactory()) {
            // La inicialización de Hibernate ejecuta validate.
        } finally {
            StandardServiceRegistryBuilder.destroy(registry);
        }
    }
}
