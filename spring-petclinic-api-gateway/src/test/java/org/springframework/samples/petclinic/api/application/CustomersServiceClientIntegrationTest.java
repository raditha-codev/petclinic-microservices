package org.springframework.samples.petclinic.api.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.contract.stubrunner.StubFinder;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.samples.petclinic.api.dto.OwnerDetails;
import org.springframework.samples.petclinic.api.dto.PetDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureStubRunner(
    ids = "org.springframework.samples.petclinic.client:spring-petclinic-customers-service:+:stubs",
    stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
class CustomersServiceClientIntegrationTest {

    private static final int OWNER_ID = 1;

    @Autowired
    private StubFinder stubFinder;

    private CustomersServiceClient customersServiceClient;

    @BeforeEach
    void setUp() {
        customersServiceClient = new CustomersServiceClient(WebClient.builder());
        customersServiceClient.setHostname(stubFinder.findStubUrl("spring-petclinic-customers-service").toString());
    }

    @Test
    void getOwner_withAvailableCustomersService() {
        Mono<OwnerDetails> ownerMono = customersServiceClient.getOwner(OWNER_ID);

        OwnerDetails owner = ownerMono.block();
        assertNotNull(owner);
        assertEquals(OWNER_ID, owner.id());
        assertEquals("George", owner.firstName());
        assertEquals("Franklin", owner.lastName());
        assertEquals("110 W. Liberty St.", owner.address());
        assertEquals("Madison", owner.city());
        assertEquals("6085551023", owner.telephone());
        assertNotNull(owner.pets());
        assertEquals(1, owner.pets().size());

        PetDetails pet = owner.pets().get(0);
        assertEquals(1, pet.id());
        assertEquals("Leo", pet.name());
        assertEquals("2010-09-07T00:00:00.000Z", pet.birthDate());
        assertNotNull(pet.type());
        assertEquals("cat", pet.type().name());
    }

}
