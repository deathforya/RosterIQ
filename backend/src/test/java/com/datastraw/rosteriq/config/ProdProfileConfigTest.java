package com.datastraw.rosteriq.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("prod")
class ProdProfileConfigTest {

    @Autowired
    private Environment environment;

    @Test
    void springdocDisabledByDefaultInProdProfile() {
        assertThat(environment.getProperty("springdoc.api-docs.enabled")).isEqualTo("false");
        assertThat(environment.getProperty("springdoc.swagger-ui.enabled")).isEqualTo("false");
    }

    @Test
    void prodProfileDoesNotEnableDebugLogging() {
        assertThat(environment.getProperty("logging.level.com.datastraw.rosteriq")).isNotEqualTo("DEBUG");
    }

    @Test
    void defaultProfileIsProdSoBareRunsNeverExposeSwagger() throws Exception {
        String yml = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/application.yml"));
        assertThat(yml).contains("active: ${SPRING_PROFILES_ACTIVE:prod}");
        String dev = java.nio.file.Files.readString(java.nio.file.Path.of("src/main/resources/application-dev.yml"));
        assertThat(dev).contains("enabled: ${SPRINGDOC_ENABLED:true}");
        String env = java.nio.file.Files.readString(java.nio.file.Path.of(".env.example"));
        assertThat(env).contains("SPRING_PROFILES_ACTIVE=dev");
    }
}
