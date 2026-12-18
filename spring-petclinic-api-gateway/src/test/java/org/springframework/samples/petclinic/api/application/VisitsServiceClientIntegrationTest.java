package org.springframework.samples.petclinic.api.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerPort;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.samples.petclinic.api.dto.Visits;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
    classes = VisitsServiceClientIntegrationTest.TestConfig.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@AutoConfigureStubRunner(
    ids = "org.springframework.samples.petclinic.visits:spring-petclinic-visits-service:+:stubs",
    stubsMode = StubRunnerProperties.StubsMode.CLASSPATH
)
class VisitsServiceClientIntegrationTest {

    private static final Integer PET_ID = 1;

    @StubRunnerPort("spring-petclinic-visits-service")
    private int stubPort;

    private VisitsServiceClient visitsServiceClient;

    @BeforeEach
    void setUp() {
        visitsServiceClient = new VisitsServiceClient(WebClient.builder());
        visitsServiceClient.setHostname("http://localhost:" + stubPort + "/");
    }

    @Test
    void getVisitsForPets_withAvailableVisitsService() {
        Mono<Visits> visits = visitsServiceClient.getVisitsForPets(Collections.singletonList(PET_ID));

        assertVisitDescriptionEquals(visits.block(), PET_ID, "test visit");
    }

    private void assertVisitDescriptionEquals(Visits visits, int petId, String description) {
        assertNotNull(visits);
        assertEquals(1, visits.items().size());
        assertNotNull(visits.items().get(0));
        assertEquals(5, visits.items().get(0).id());
        assertEquals(petId, visits.items().get(0).petId());
        assertEquals("2018-11-15", visits.items().get(0).date());
        assertEquals(description, visits.items().get(0).description());
    }

    @Configuration
    static class TestConfig {
    }
}
