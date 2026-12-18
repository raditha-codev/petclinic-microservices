package org.springframework.samples.petclinic.customers.web;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.samples.petclinic.customers.model.Owner;
import org.springframework.samples.petclinic.customers.model.OwnerRepository;
import org.springframework.samples.petclinic.customers.model.Pet;
import org.springframework.samples.petclinic.customers.model.PetType;
import org.springframework.samples.petclinic.customers.web.mapper.OwnerEntityMapper;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import static org.mockito.BDDMockito.given;

@WebMvcTest(OwnerResource.class)
@ActiveProfiles("test")
public abstract class ContractVerifierBase {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OwnerRepository ownerRepository;

    @MockitoBean
    private OwnerEntityMapper ownerEntityMapper;

    @BeforeEach
    void setup() {
        RestAssuredMockMvc.mockMvc(mockMvc);

        Owner george = createOwner(
            1, "George", "Franklin", "110 W. Liberty St.", "Madison", "6085551023",
            createPet(1, "Leo", "2010-09-07", 1, "cat")
        );
        Owner betty = createOwner(
            2, "Betty", "Davis", "638 Cardinal Ave.", "Sun Prairie", "6085551749",
            createPet(2, "Basil", "2012-08-06", 6, "hamster")
        );

        given(ownerRepository.findById(1)).willReturn(Optional.of(george));
        given(ownerRepository.findAll()).willReturn(List.of(george, betty));
    }

    private Owner createOwner(int id, String firstName, String lastName, String address, String city,
                              String telephone, Pet pet) {
        Owner owner = new Owner();
        ReflectionTestUtils.setField(owner, "id", id);
        owner.setFirstName(firstName);
        owner.setLastName(lastName);
        owner.setAddress(address);
        owner.setCity(city);
        owner.setTelephone(telephone);
        owner.addPet(pet);
        return owner;
    }

    private Pet createPet(int id, String name, String birthDate, int typeId, String typeName) {
        PetType petType = new PetType();
        petType.setId(typeId);
        petType.setName(typeName);

        Pet pet = new Pet();
        pet.setId(id);
        pet.setName(name);
        pet.setBirthDate(Date.from(LocalDate.parse(birthDate).atStartOfDay(ZoneOffset.UTC).toInstant()));
        pet.setType(petType);
        return pet;
    }
}
