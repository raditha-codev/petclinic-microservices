package org.springframework.samples.petclinic.genai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.contract.stubrunner.StubFinder;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.samples.petclinic.genai.dto.OwnerDetails;
import org.springframework.samples.petclinic.genai.dto.PetDetails;

import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

@SpringBootTest(
    classes = AIDataProviderContractTest.TestConfig.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
@AutoConfigureStubRunner(
    ids = "org.springframework.samples.petclinic.client:spring-petclinic-customers-service:+:stubs",
    stubsMode = StubRunnerProperties.StubsMode.LOCAL
)
class AIDataProviderContractTest {

    @Configuration
    static class TestConfig {
    }

    @Autowired
    private StubFinder stubFinder;

    private AIDataProvider aiDataProvider;

    @BeforeEach
    void setUp() throws Exception {
        URI stubUri = stubFinder.findStubUrl("spring-petclinic-customers-service").toURI();
        ServiceInstance serviceInstance = new DefaultServiceInstance(
            "customers-service-1",
            "customers-service",
            stubUri.getHost(),
            stubUri.getPort(),
            false
        );

        DiscoveryClient discoveryClient = mock(DiscoveryClient.class);
        given(discoveryClient.getInstances("customers-service")).willReturn(List.of(serviceInstance));

        aiDataProvider = new AIDataProvider(mock(VectorStore.class), discoveryClient);
    }

    @Test
    void getAllOwners_deserializesCustomersServiceStubResponse() {
        List<OwnerDetails> owners = aiDataProvider.getAllOwners();

        assertNotNull(owners);
        assertEquals(2, owners.size());

        OwnerDetails george = owners.get(0);
        assertEquals(1, george.id());
        assertEquals("George", george.firstName());
        assertEquals("Franklin", george.lastName());
        assertEquals("110 W. Liberty St.", george.address());
        assertEquals("Madison", george.city());
        assertEquals("6085551023", george.telephone());
        assertEquals(1, george.pets().size());
        PetDetails leo = george.pets().get(0);
        assertEquals(1, leo.id());
        assertEquals("Leo", leo.name());
        assertEquals("2010-09-07T00:00:00.000Z", leo.birthDate());
        assertNotNull(leo.type());
        assertEquals("cat", leo.type().name());

        OwnerDetails betty = owners.get(1);
        assertEquals(2, betty.id());
        assertEquals("Betty", betty.firstName());
        assertEquals("Davis", betty.lastName());
        assertEquals("638 Cardinal Ave.", betty.address());
        assertEquals("Sun Prairie", betty.city());
        assertEquals("6085551749", betty.telephone());
        assertEquals(1, betty.pets().size());
        PetDetails basil = betty.pets().get(0);
        assertEquals(2, basil.id());
        assertEquals("Basil", basil.name());
        assertEquals("2012-08-06T00:00:00.000Z", basil.birthDate());
        assertNotNull(basil.type());
        assertEquals("hamster", basil.type().name());
    }

}
