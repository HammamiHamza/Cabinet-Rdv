package com.cabinet.rdv.web;

import com.cabinet.rdv.domain.Doctor;
import com.cabinet.rdv.domain.Patient;
import com.cabinet.rdv.domain.Role;
import com.cabinet.rdv.domain.User;
import com.cabinet.rdv.repo.DoctorRepository;
import com.cabinet.rdv.repo.PatientRepository;
import com.cabinet.rdv.repo.UserRepository;
import com.cabinet.rdv.support.TestClockConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestClockConfig.class)
@Transactional
class SecurityIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired DoctorRepository doctors;
    @Autowired PatientRepository patients;
    @Autowired PasswordEncoder encoder;

    @BeforeEach
    void setUp() {
        Doctor d = new Doctor();
        d.setFullName("Dr. Ben Salah");
        d = doctors.save(d);

        users.save(user("secretaire@test.tn", "Secret123!", "Sonia", Role.SECRETARY, null, null));
        users.save(user("medecin@test.tn", "Medecin123!", "Dr. Ben Salah", Role.DOCTOR, d, null));

        Patient p = new Patient();
        p.setFirstName("Leïla");
        p.setLastName("Mansouri");
        p.setPhone("22 333 444");
        p = patients.save(p);
        users.save(user("patient@test.tn", "Patient123!", "Leïla Mansouri", Role.PATIENT, null, p));
    }

    @Test
    void staffEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/appointments").param("from", "2027-01-04T00:00:00").param("to", "2027-01-11T00:00:00"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginReturnsATokenAndTheRole() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"secretaire@test.tn\",\"password\":\"Secret123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.role").value("SECRETARY"));
    }

    @Test
    void aDoctorAccountIsLinkedToItsDoctorRecord() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"medecin@test.tn\",\"password\":\"Medecin123!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.doctorId").isNumber());
    }

    @Test
    void aWrongPasswordIsRejectedWithAReadableMessage() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"secretaire@test.tn\",\"password\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("E-mail ou mot de passe incorrect."));
    }

    @Test
    void aPatientCannotReachStaffEndpoints() throws Exception {
        String token = login("patient@test.tn", "Patient123!");

        mvc.perform(get("/api/patients").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void staffCannotUseThePatientPortal() throws Exception {
        String token = login("secretaire@test.tn", "Secret123!");

        mvc.perform(get("/api/portal/appointments").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void onlyDoctorsCanAddDoctors() throws Exception {
        String body = "{\"fullName\":\"Dr. Nouveau\",\"specialty\":\"ORL\"}";

        mvc.perform(post("/api/doctors").header("Authorization", "Bearer " + login("secretaire@test.tn", "Secret123!"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/doctors").header("Authorization", "Bearer " + login("medecin@test.tn", "Medecin123!"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("Dr. Nouveau"));
    }

    @Test
    void aPatientCanRegisterThenUseThePortal() throws Exception {
        String registration = "{\"firstName\":\"Karim\",\"lastName\":\"Jlassi\",\"phone\":\"50 555 666\","
                + "\"email\":\"karim@test.tn\",\"password\":\"MotDePasse1\"}";

        String body = mvc.perform(post("/api/public/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(body, "$.token");

        mvc.perform(get("/api/portal/doctors").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("Dr. Ben Salah"));

        // Un second compte avec la même adresse est refusé.
        mvc.perform(post("/api/public/register").contentType(MediaType.APPLICATION_JSON).content(registration))
                .andExpect(status().isConflict());
    }

    @Test
    void registrationRejectsAShortPassword() throws Exception {
        mvc.perform(post("/api/public/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"A\",\"lastName\":\"B\",\"phone\":\"20 111 222\",\"email\":\"a@b.tn\",\"password\":\"court\"}"))
                .andExpect(status().isBadRequest());
    }

    private String login(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private User user(String email, String password, String name, Role role, Doctor doctor, Patient patient) {
        User u = new User();
        u.setEmail(email);
        u.setPasswordHash(encoder.encode(password));
        u.setFullName(name);
        u.setRole(role);
        u.setDoctor(doctor);
        u.setPatient(patient);
        return u;
    }
}
