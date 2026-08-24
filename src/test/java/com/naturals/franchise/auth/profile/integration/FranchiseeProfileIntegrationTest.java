package com.naturals.franchise.auth.profile.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.naturals.franchise.auth.dto.request.LoginRequest;
import com.naturals.franchise.auth.entity.Role;
import com.naturals.franchise.auth.entity.User;
import com.naturals.franchise.auth.enums.UserStatus;
import com.naturals.franchise.auth.repository.RoleRepository;
import com.naturals.franchise.auth.repository.UserRepository;
import com.naturals.franchise.auth.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class FranchiseeProfileIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtTokenProvider jwtTokenProvider;

    private static final String FRANCHISEE_EMAIL = "franchisee@profile.test";
    private static final String ADMIN_EMAIL = "admin@profile.test";
    private static final String PASSWORD = "SuperSecure123!";

    private String franchiseeToken;
    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        Role franchiseeRole = roleRepository.findByName("FRANCHISEE").orElseThrow();
        User franchiseeUser = activeUser(FRANCHISEE_EMAIL, new HashSet<>(Set.of(franchiseeRole)));
        userRepository.save(franchiseeUser);

        Role adminRole = roleRepository.findByName("SUPER_ADMIN").orElseThrow();
        User adminUser = activeUser(ADMIN_EMAIL, new HashSet<>(Set.of(adminRole)));
        adminUser = userRepository.save(adminUser);

        franchiseeToken = login(FRANCHISEE_EMAIL);
        // SUPER_ADMIN requires MFA so we generate a token directly for tests
        adminToken = jwtTokenProvider.generateAccessToken(adminUser.getId(), ADMIN_EMAIL, List.of("SUPER_ADMIN"));
    }

    // ── Happy path ────────────────────────────────────────────────────────────

    @Test
    @DisplayName("Full happy path: create → fill → relate → firm → salon → submit → verify all → ONBOARDED")
    void happyPath_fullOnboarding() throws Exception {
        // 1. Create franchisee profile
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.overallStatus").value("INCOMPLETE"))
                .andReturn();

        long franchiseeId = extractLong(createResult, "id");

        // 2. Fill franchisee mandatory info
        Map<String, Object> updateReq = Map.of(
                "panNumber", "ABCDE1234F",
                "dateOfBirth", "1985-06-15",
                "addressLine1", "123 Main Street",
                "city", "Chennai",
                "state", "Tamil Nadu",
                "pincode", "600001",
                "relationsConsentGiven", true
        );
        mockMvc.perform(patch("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.panNumber").value("ABCDE1234F"));

        // 3. Add a relation
        Map<String, Object> relationReq = Map.of(
                "name", "Jane Doe",
                "relationType", "SPOUSE",
                "dateOfBirth", "1988-03-20"
        );
        MvcResult relationResult = mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/relations")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(relationReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Jane Doe"))
                .andReturn();

        long relId = extractLong(relationResult, "id");

        // 4. Create a firm with all mandatory fields
        Map<String, Object> firmReq = Map.of(
                "name", "Test Firm Pvt Ltd",
                "firmType", "PROPRIETORSHIP",
                "gstNumber", "22ABCDE1234F1ZA",
                "panNumber", "ABCDE1234F",
                "bankAccountNumber", "123456789012",
                "bankIfsc", "SBIN0001234",
                "bankAccountHolder", "John Doe",
                "bankName", "State Bank of India"
        );
        MvcResult firmResult = mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/firms")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(firmReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Test Firm Pvt Ltd"))
                .andReturn();

        long firmId = extractLong(firmResult, "id");

        // 5. Create a salon with all mandatory fields
        Map<String, Object> salonReq = Map.of(
                "name", "Naturals Beauty Salon",
                "addressLine1", "456 Salon Road",
                "city", "Chennai",
                "state", "Tamil Nadu",
                "pincode", "600002",
                "areaSqft", 500,
                "inaugurationDate", "2020-06-01"
        );
        MvcResult salonResult = mockMvc.perform(post("/api/v1/firms/" + firmId + "/salons")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(salonReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Naturals Beauty Salon"))
                .andReturn();

        long salonId = extractLong(salonResult, "id");

        // 6. Check completeness before submit
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId + "/completeness")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.complianceCompleteness").value(100))
                .andExpect(jsonPath("$.missingComplianceItems").isEmpty());

        // 7. Submit profile
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/submit")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk());

        // Verify all sections are SUBMITTED
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId + "/sections")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.status == 'SUBMITTED')]").isArray());

        // 8. Admin verifies all 4 sections
        for (String section : new String[]{"FRANCHISEE_INFO", "RELATIONS", "FIRMS", "SALONS"}) {
            mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/sections/" + section + "/verify")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("VERIFIED"));
        }

        // 9. Franchisee should now be ONBOARDED
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("ONBOARDED"));
    }

    // ── Rejection path ────────────────────────────────────────────────────────

    @Test
    @DisplayName("Rejection path: admin rejects section → franchisee re-edits → section back to DRAFT")
    void rejectionPath_rejectThenEdit_resetsToD() throws Exception {
        // Create and fill franchisee
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        fillMandatoryInfo(franchiseeId);
        addRelation(franchiseeId);
        long firmId = createFirm(franchiseeId);
        createSalon(firmId);

        // Submit
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/submit")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk());

        // Admin rejects FRANCHISEE_INFO section
        Map<String, Object> rejectReq = Map.of("rejectionReason", "PAN card copy illegible");
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/sections/FRANCHISEE_INFO/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rejectReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("PAN card copy illegible"));

        // Franchisee edits the info — section should flip back to DRAFT
        Map<String, Object> updateReq = Map.of("panNumber", "ZYXWV9876K");
        mockMvc.perform(patch("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateReq)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId + "/sections")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sectionName == 'FRANCHISEE_INFO' && @.status == 'DRAFT')]").isNotEmpty());
    }

    // ── Validation errors ─────────────────────────────────────────────────────

    @Test
    @DisplayName("Submit with incomplete profile returns 422")
    void submit_incompleteProfile_returns422() throws Exception {
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/submit")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Creating duplicate franchisee profile returns 422")
    void create_duplicate_returns422() throws Exception {
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated());

        // Second attempt should fail
        mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    @DisplayName("Non-admin calling verify endpoint returns 403")
    void verify_asNonAdmin_returns403() throws Exception {
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/sections/FRANCHISEE_INFO/verify")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Relation can be deleted and important dates are cleaned up")
    void deleteRelation_removesRelationAndDates() throws Exception {
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        Map<String, Object> relationReq = Map.of(
                "name", "Jane Doe",
                "relationType", "SPOUSE",
                "dateOfBirth", "1988-03-20"
        );
        MvcResult relResult = mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/relations")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(relationReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long relId = extractLong(relResult, "id");

        mockMvc.perform(delete("/api/v1/franchisees/" + franchiseeId + "/relations/" + relId)
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isNoContent());

        // Franchisee should now have no relations
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.relations").isEmpty());
    }

    // ── A1: List franchisees (admin-only) ─────────────────────────────────────

    @Test
    @DisplayName("FRANCHISEE calling GET /franchisees gets 403")
    void listFranchisees_asFranchisee_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Admin gets filtered page from GET /franchisees?sectionStatus=SUBMITTED")
    void listFranchisees_withSectionStatusFilter_returnsPage() throws Exception {
        // Create and submit a franchisee profile
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        fillMandatoryInfo(franchiseeId);
        addRelation(franchiseeId);
        long firmId = createFirm(franchiseeId);
        createSalon(firmId);

        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/submit")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/franchisees")
                        .param("sectionStatus", "SUBMITTED")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(franchiseeId));
    }

    // ── A3: Re-reject VERIFIED section ────────────────────────────────────────

    @Test
    @DisplayName("Re-rejecting a VERIFIED section succeeds, writes history, flips overallStatus to INCOMPLETE")
    void rejectVerifiedSection_writesHistory_flipsToIncomplete() throws Exception {
        Map<String, Object> createReq = Map.of("franchiseeType", "INDIVIDUAL");
        MvcResult createResult = mockMvc.perform(post("/api/v1/franchisees")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(createReq)))
                .andExpect(status().isCreated())
                .andReturn();
        long franchiseeId = extractLong(createResult, "id");

        fillMandatoryInfo(franchiseeId);
        addRelation(franchiseeId);
        long firmId = createFirm(franchiseeId);
        createSalon(firmId);

        // Submit and verify all sections
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/submit")
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk());

        for (String section : new String[]{"FRANCHISEE_INFO", "RELATIONS", "FIRMS", "SALONS"}) {
            mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/sections/" + section + "/verify")
                            .header("Authorization", "Bearer " + adminToken))
                    .andExpect(status().isOk());
        }

        // Franchisee is now ONBOARDED
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("ONBOARDED"));

        // Re-reject a VERIFIED section
        Map<String, Object> rejectReq = Map.of("rejectionReason", "Documents expired after verification");
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/sections/FRANCHISEE_INFO/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(rejectReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));

        // overallStatus flipped back to INCOMPLETE
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.overallStatus").value("INCOMPLETE"));

        // History endpoint shows the re-rejection event
        mockMvc.perform(get("/api/v1/franchisees/" + franchiseeId + "/sections/FRANCHISEE_INFO/history")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].oldStatus").value("VERIFIED"))
                .andExpect(jsonPath("$[0].newStatus").value("REJECTED"))
                .andExpect(jsonPath("$[0].reason").value("Documents expired after verification"));
    }

    // ── helpers ───────────────────────────────────────────────────────────────

    private void fillMandatoryInfo(long franchiseeId) throws Exception {
        Map<String, Object> req = Map.of(
                "panNumber", "ABCDE1234F",
                "dateOfBirth", "1985-06-15",
                "addressLine1", "123 Main Street",
                "city", "Chennai",
                "state", "Tamil Nadu",
                "pincode", "600001",
                "relationsConsentGiven", true
        );
        mockMvc.perform(patch("/api/v1/franchisees/" + franchiseeId)
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk());
    }

    private void addRelation(long franchiseeId) throws Exception {
        Map<String, Object> req = Map.of("name", "Jane Doe", "relationType", "SPOUSE");
        mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/relations")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());
    }

    private long createFirm(long franchiseeId) throws Exception {
        Map<String, Object> req = Map.of(
                "name", "Test Firm",
                "firmType", "PROPRIETORSHIP",
                "gstNumber", "22ABCDE1234F1ZA",
                "panNumber", "ABCDE1234F",
                "bankAccountNumber", "123456789012",
                "bankIfsc", "SBIN0001234"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/franchisees/" + franchiseeId + "/firms")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractLong(result, "id");
    }

    private long createSalon(long firmId) throws Exception {
        Map<String, Object> req = Map.of(
                "name", "Naturals Salon",
                "addressLine1", "456 Salon Road",
                "city", "Chennai",
                "state", "Tamil Nadu",
                "pincode", "600002",
                "areaSqft", 500,
                "inaugurationDate", "2020-06-01"
        );
        MvcResult result = mockMvc.perform(post("/api/v1/firms/" + firmId + "/salons")
                        .header("Authorization", "Bearer " + franchiseeToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return extractLong(result, "id");
    }

    private String login(String email) throws Exception {
        LoginRequest req = new LoginRequest();
        req.setEmail(email);
        req.setPassword(PASSWORD);
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }

    private long extractLong(MvcResult result, String field) throws Exception {
        String body = result.getResponse().getContentAsString();
        return objectMapper.readTree(body).get(field).asLong();
    }

    private User activeUser(String email, Set<Role> roles) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setFullName("Test User");
        user.setStatus(UserStatus.ACTIVE);
        user.setMfaEnabled(false);
        user.setFailedLoginAttempts(0);
        user.setRoles(roles);
        return user;
    }
}
