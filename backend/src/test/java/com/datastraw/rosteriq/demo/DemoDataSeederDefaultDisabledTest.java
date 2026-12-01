package com.datastraw.rosteriq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest
class DemoDataSeederDefaultDisabledTest {

    @Autowired
    private ApplicationContext context;

    @Test
    void seederIsNotRegisteredWithoutExplicitOptIn() {
        assertThat(context.getBeansOfType(DemoDataSeeder.class)).isEmpty();
    }
}
