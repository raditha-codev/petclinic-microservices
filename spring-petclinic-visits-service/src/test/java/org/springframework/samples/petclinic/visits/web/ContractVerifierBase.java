package org.springframework.samples.petclinic.visits.web;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.samples.petclinic.visits.model.Visit;
import org.springframework.samples.petclinic.visits.model.VisitRepository;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Date;
import java.util.List;

import static org.mockito.BDDMockito.given;

@WebMvcTest(VisitResource.class)
@ActiveProfiles("test")
public abstract class ContractVerifierBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VisitRepository visitRepository;

    @BeforeEach
    void setUp() {
        Visit visit = Visit.VisitBuilder.aVisit()
            .id(5)
            .date(Date.from(Instant.parse("2018-11-15T00:00:00Z")))
            .description("test visit")
            .petId(1)
            .build();

        given(visitRepository.findByPetIdIn(List.of(1))).willReturn(List.of(visit));

        RestAssuredMockMvc.mockMvc(mockMvc);
    }
}
