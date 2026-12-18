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

import java.time.LocalDate;
import java.time.ZoneOffset;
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
    void setup() {
        RestAssuredMockMvc.mockMvc(mockMvc);

        Date visitDate = Date.from(LocalDate.of(2018, 11, 15).atStartOfDay(ZoneOffset.UTC).toInstant());
        Visit visit = Visit.VisitBuilder.aVisit()
            .id(5)
            .petId(1)
            .date(visitDate)
            .description("test visit")
            .build();

        given(visitRepository.findByPetIdIn(List.of(1))).willReturn(List.of(visit));
    }
}
