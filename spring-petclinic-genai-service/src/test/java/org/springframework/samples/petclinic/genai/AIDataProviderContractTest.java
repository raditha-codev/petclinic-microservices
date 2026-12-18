package org.springframework.samples.petclinic.genai;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.cloud.contract.stubrunner.spring.AutoConfigureStubRunner;
import org.springframework.cloud.contract.stubrunner.spring.StubRunnerPort;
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
    stubsMode = StubRunnerProperties.StubsMode.CLASSPATH
)
class AIDataProviderContractTest {

    @StubRunnerPort("spring-petclinic-customers-service")
    private int stubPort;

    private AIDataProvider aiDataProvider;

    @BeforeEach
    void setUp() {
        VectorStore vectorStore = mock(VectorStore.class);
        DiscoveryClient discoveryClient = mock(DiscoveryClient.class);
        ServiceInstance serviceInstance = mock(ServiceInstance.class);

        given(serviceInstance.getUri()).willReturn(URI.create("http://localhost:" + stubPort));
        given(discoveryClient.getInstances("customers-service")).willReturn(List.of(serviceInstance));

        aiDataProvider = new AIDataProvider(vectorStore, discoveryClient);
    }

    @Test
    void getAllOwners_returnsOwnersFromCustomersServiceStub() {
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
        assertEquals("2000-09-07T00:00:00.000Z", leo.birthDate());
        assertNotNull(leo.type());
        assertEquals("cat", leo.type().name());

        OwnerDetails betty = owners.get(1);
        assertEquals(2, betty.id());
        assertEquals("Betty", betty.firstName());
        assertEquals("Davis", betty.lastName());
        assertEquals(1, betty.pets().size());
        assertEquals("Basil", betty.pets().get(0).name());
        assertEquals("hamster", betty.pets().get(0).type().name());
    }

    @Configuration
    static class TestConfig {
    }
}
