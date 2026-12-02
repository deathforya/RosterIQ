package com.datastraw.rosteriq.demo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.datastraw.rosteriq.entity.Employee;
import com.datastraw.rosteriq.entity.Pod;
import com.datastraw.rosteriq.entity.enums.EmployeeStatus;
import com.datastraw.rosteriq.repository.PodRepository;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:rosteriq-seeder-podlead;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
        "rosteriq.demo.seed.enabled=true",
        "rosteriq.demo.seed.anchor-date=2026-12-01"
})
class DemoDataSeederPodLeadTest {

    @Autowired
    private DemoDataSeeder seeder;

    @Autowired
    private PodRepository podRepository;

    @Test
    @org.springframework.transaction.annotation.Transactional
    void seedingAssignsActiveDistinctPodLeadsAndIsIdempotent() {
        seeder.run();

        var pods = podRepository.findAll();
        assertThat(pods).hasSize(3);

        Set<UUID> leadIds = new HashSet<>();
        for (Pod pod : pods) {
            Employee lead = pod.getLead();
            assertThat(lead).as("pod %s must have a lead", pod.getName()).isNotNull();
            assertThat(lead.getStatus()).isEqualTo(EmployeeStatus.ACTIVE);
            assertThat(lead.getPod()).isNotNull();
            assertThat(lead.getPod().getId()).isEqualTo(pod.getId());
            assertThat(leadIds.add(lead.getId())).as("leads must be distinct").isTrue();
        }

        seeder.run();

        assertThat(podRepository.findAll())
                .hasSize(3)
                .allSatisfy(pod -> assertThat(pod.getLead()).isNotNull());
    }
}
