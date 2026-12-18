package org.springframework.samples.petclinic.api.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerPort;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.samples.petclinic.api.dto.OwnerDetails;
import org.springframework.samples.petclinic.api.dto.PetDetails;
import org.springframework.web.reactive.function.client.WebClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
    classes = CustomersServiceClientIntegrationTest.TestConfig.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@AutoConfigureStubRunner(
    ids = "org.springframework.samples.petclinic.client:spring-petclinic-customers-service:+:stubs",
    stubsMode = StubRunnerProperties.StubsMode.CLASSPATH
)
class CustomersServiceClientIntegrationTest {

    @StubRunnerPort("spring-petclinic-customers-service")
    private int stubPort;

    private CustomersServiceClient customersServiceClient;

    @BeforeEach
    void setUp() {
        customersServiceClient = new CustomersServiceClient(WebClient.builder());
        customersServiceClient.setHostname("http://localhost:" + stubPort + "/");
    }

    @Test
    void getOwner_withAvailableCustomersService() {
        OwnerDetails owner = customersServiceClient.getOwner(1).block();

        assertNotNull(owner);
        assertEquals(1, owner.id());
        assertEquals("George", owner.firstName());
        assertEquals("Franklin", owner.lastName());
        assertEquals("110 W. Liberty St.", owner.address());
        assertEquals("Madison", owner.city());
        assertEquals("6085551023", owner.telephone());
        assertEquals(1, owner.pets().size());

        PetDetails pet = owner.pets().get(0);
        assertEquals(1, pet.id());
        assertEquals("Leo", pet.name());
        assertEquals("2000-09-07T00:00:00.000Z", pet.birthDate());
        assertNotNull(pet.type());
        assertEquals("cat", pet.type().name());
    }

    @Configuration
    static class TestConfig {
    }
}
