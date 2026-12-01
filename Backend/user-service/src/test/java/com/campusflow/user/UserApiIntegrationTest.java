package com.campusflow.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class UserApiIntegrationTest {

    private static final String ADMIN_EMAIL = "admin@campusflow.tn";
    private static final String ADMIN_PASSWORD = "Admin@12345";
    private static final String PASSWORD = "Student123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    // ------------------------------------------------------------------ helpers

    private JsonNode json(MvcResult result) throws Exception {
        return mapper.readTree(result.getResponse().getContentAsString());
    }

    private String registerBody(String email, String studentNumber) {
        String student = studentNumber == null ? ""
                : ",\"studentProfile\":{\"studentNumber\":\"" + studentNumber
                + "\",\"major\":\"Génie logiciel\",\"studyLevel\":\"3ème année\"}";
        return "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\","
                + "\"firstName\":\"Rana\",\"lastName\":\"Ben Atig\",\"phone\":\"+21620123456\"" + student + "}";
    }

    /** Inscrit un utilisateur et retourne son id. */
    private long registerUser(String email) throws Exception {
        MvcResult result = mvc.perform(post("/api/users/register")
                        .contentType(MediaType.APPLICATION_JSON).content(registerBody(email, null)))
                .andExpect(status().isCreated())
                .andReturn();
        return json(result).get("id").asLong();
    }

    private JsonNode loginAs(String email, String password) throws Exception {
        MvcResult result = mvc.perform(post("/api/users/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return json(result);
    }

    private String tokenOf(String email, String password) throws Exception {
        return "Bearer " + loginAs(email, password).get("accessToken").asText();
    }

    private String adminToken() throws Exception {
        return tokenOf(ADMIN_EMAIL, ADMIN_PASSWORD);
    }

    // ------------------------------------------------------------------ inscription

    @Test
    void registerCreatesStudentWithProfileAndNeverExposesPassword() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("Rana@Campusflow.tn", "21IT0457")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.email").value("rana@campusflow.tn"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.roles[0]").value("STUDENT"))
                .andExpect(jsonPath("$.profile.firstName").value("Rana"))
                .andExpect(jsonPath("$.profile.studentProfile.studentNumber").value("21IT0457"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void registerValidationErrorsReturn400() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"short\",\"firstName\":\"\",\"lastName\":\"X\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists())
                .andExpect(jsonPath("$.errors.firstName").exists());
    }

    @Test
    void registerDuplicateEmailOrStudentNumberReturns409() throws Exception {
        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("rana@campusflow.tn", "21IT0457")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("RANA@campusflow.tn", null)))
                .andExpect(status().isConflict());

        mvc.perform(post("/api/users/register").contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody("other@campusflow.tn", "21IT0457")))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ connexion

    @Test
    void loginReturnsJwtAndWrongCredentialsReturn401() throws Exception {
        registerUser("rana@campusflow.tn");

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rana@campusflow.tn\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.user.email").value("rana@campusflow.tn"));

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rana@campusflow.tn\",\"password\":\"WrongPass1\"}"))
                .andExpect(status().isUnauthorized());

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@campusflow.tn\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void protectedRoutesRequireAValidToken() throws Exception {
        mvc.perform(get("/api/users/1")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/users/1").header("Authorization", "Bearer not.a.jwt"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ lecture / droits

    @Test
    void userCanReadAndUpdateOnlyHisOwnData() throws Exception {
        long ranaId = registerUser("rana@campusflow.tn");
        long otherId = registerUser("other@campusflow.tn");
        String token = tokenOf("rana@campusflow.tn", PASSWORD);

        // lecture d'un compte : autorisée pour tout utilisateur connecté (utile aux autres microservices)
        mvc.perform(get("/api/users/" + otherId).header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("other@campusflow.tn"));

        // modification de son propre profil : OK
        mvc.perform(put("/api/users/" + ranaId + "/profile").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Rana\",\"lastName\":\"Ben Atig\",\"bio\":\"Etudiante en GL\","
                                + "\"studentProfile\":{\"studentNumber\":\"21IT0457\",\"major\":\"Génie logiciel\",\"studyLevel\":\"3ème année\"}}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Etudiante en GL"))
                .andExpect(jsonPath("$.studentProfile.major").value("Génie logiciel"));

        mvc.perform(get("/api/users/" + ranaId + "/profile").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentProfile.studentNumber").value("21IT0457"));

        // modification du profil d'un autre : 403
        mvc.perform(put("/api/users/" + otherId + "/profile").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\":\"Hack\",\"lastName\":\"Er\"}"))
                .andExpect(status().isForbidden());

        // un étudiant ne peut pas lister les utilisateurs
        mvc.perform(get("/api/users").header("Authorization", token)).andExpect(status().isForbidden());
    }

    @Test
    void adminCanListAndFilterUsers() throws Exception {
        registerUser("rana@campusflow.tn");
        String admin = adminToken();

        // l'admin créé au démarrage + 1 étudiant
        mvc.perform(get("/api/users").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mvc.perform(get("/api/users?status=SUSPENDED").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void updateEmailAndConflict() throws Exception {
        long ranaId = registerUser("rana@campusflow.tn");
        registerUser("other@campusflow.tn");
        String token = tokenOf("rana@campusflow.tn", PASSWORD);

        mvc.perform(put("/api/users/" + ranaId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"rana.new@campusflow.tn\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("rana.new@campusflow.tn"));

        mvc.perform(put("/api/users/" + ranaId).header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"other@campusflow.tn\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownIdReturns404() throws Exception {
        String admin = adminToken();
        mvc.perform(get("/api/users/9999").header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/users/9999/profile").header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(get("/api/users/9999/roles").header("Authorization", admin)).andExpect(status().isNotFound());
        mvc.perform(delete("/api/users/9999").header("Authorization", admin)).andExpect(status().isNotFound());
    }

    // ------------------------------------------------------------------ rôles

    @Test
    void adminAssignsAndRemovesRoles() throws Exception {
        long id = registerUser("rana@campusflow.tn");
        String admin = adminToken();

        mvc.perform(post("/api/users/" + id + "/roles").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roleName\":\"CLUB_PRESIDENT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.roles[*]", hasItems("STUDENT", "CLUB_PRESIDENT")));

        // deuxième attribution du même rôle : 409
        mvc.perform(post("/api/users/" + id + "/roles").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roleName\":\"CLUB_PRESIDENT\"}"))
                .andExpect(status().isConflict());

        // nom de rôle inconnu : 400
        mvc.perform(post("/api/users/" + id + "/roles").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roleName\":\"SUPERMAN\"}"))
                .andExpect(status().isBadRequest());

        // les rôles et permissions sont consultables (utilisé par les autres microservices)
        mvc.perform(get("/api/users/" + id + "/roles").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[*].name", hasItems("STUDENT", "CLUB_PRESIDENT")))
                .andExpect(jsonPath("$[?(@.name=='CLUB_PRESIDENT')].permissions[*]", hasItems("CLUB_CREATE")));

        mvc.perform(delete("/api/users/" + id + "/roles/CLUB_PRESIDENT").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles.length()").value(1));

        // retirer un rôle non possédé : 404
        mvc.perform(delete("/api/users/" + id + "/roles/CLUB_PRESIDENT").header("Authorization", admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotAssignRoles() throws Exception {
        long id = registerUser("rana@campusflow.tn");
        String token = tokenOf("rana@campusflow.tn", PASSWORD);

        mvc.perform(post("/api/users/" + id + "/roles").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"roleName\":\"ADMIN\"}"))
                .andExpect(status().isForbidden());
    }

    // ------------------------------------------------------------------ statut

    @Test
    void suspendedAccountCannotLoginAndOldTokenStopsWorking() throws Exception {
        long id = registerUser("rana@campusflow.tn");
        String studentToken = tokenOf("rana@campusflow.tn", PASSWORD);
        String admin = adminToken();

        mvc.perform(patch("/api/users/" + id + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"SUSPENDED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"));

        // mot de passe correct mais compte suspendu : 403
        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rana@campusflow.tn\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isForbidden());

        // le token émis avant la suspension n'est plus accepté
        mvc.perform(get("/api/users/" + id).header("Authorization", studentToken))
                .andExpect(status().isUnauthorized());

        // réactivation
        mvc.perform(patch("/api/users/" + id + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/users/" + id).header("Authorization", studentToken))
                .andExpect(status().isOk());
    }

    @Test
    void statusRulesAndValidation() throws Exception {
        long id = registerUser("rana@campusflow.tn");
        String studentToken = tokenOf("rana@campusflow.tn", PASSWORD);
        JsonNode adminLogin = loginAs(ADMIN_EMAIL, ADMIN_PASSWORD);
        String admin = "Bearer " + adminLogin.get("accessToken").asText();
        long adminId = adminLogin.get("user").get("id").asLong();

        // un étudiant ne peut pas changer un statut
        mvc.perform(patch("/api/users/" + id + "/status").header("Authorization", studentToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());

        // un admin ne peut pas modifier son propre statut
        mvc.perform(patch("/api/users/" + adminId + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"INACTIVE\"}"))
                .andExpect(status().isForbidden());

        // statut invalide ou manquant : 400
        mvc.perform(patch("/api/users/" + id + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"BANNED\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/users/" + id + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ------------------------------------------------------------------ suppression

    @Test
    void adminDeletesUserWithProfileAndRoles() throws Exception {
        long id = registerUser("rana@campusflow.tn");
        String admin = adminToken();

        mvc.perform(delete("/api/users/" + id).header("Authorization", admin)).andExpect(status().isNoContent());
        mvc.perform(get("/api/users/" + id).header("Authorization", admin)).andExpect(status().isNotFound());

        mvc.perform(post("/api/users/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"rana@campusflow.tn\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isUnauthorized());
    }

    // ------------------------------------------------------------------ rôles / permissions (CRUD)

    @Test
    void rolesAreSeededAndEditableByAdminOnly() throws Exception {
        registerUser("rana@campusflow.tn");
        String admin = adminToken();
        String student = tokenOf("rana@campusflow.tn", PASSWORD);

        mvc.perform(get("/api/roles").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[*].name", hasItems("ADMIN", "STUDENT", "CLUB_PRESIDENT")));

        mvc.perform(get("/api/roles").header("Authorization", student)).andExpect(status().isForbidden());
        mvc.perform(get("/api/permissions").header("Authorization", student)).andExpect(status().isForbidden());
    }

    @Test
    void permissionCrudAndProtectionWhenUsedByARole() throws Exception {
        String admin = adminToken();

        MvcResult created = mvc.perform(post("/api/permissions").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"TEST_PERMISSION\",\"description\":\"Pour les tests\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("TEST_PERMISSION"))
                .andReturn();
        long permissionId = json(created).get("id").asLong();

        mvc.perform(post("/api/permissions").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"TEST_PERMISSION\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/permissions").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"lower case\"}"))
                .andExpect(status().isBadRequest());

        mvc.perform(put("/api/permissions/" + permissionId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"TEST_PERMISSION\",\"description\":\"Modifiée\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Modifiée"));

        // on l'attache au rôle STUDENT : elle ne peut plus être supprimée
        MvcResult roles = mvc.perform(get("/api/roles").header("Authorization", admin)).andReturn();
        long studentRoleId = -1;
        for (JsonNode role : json(roles)) {
            if ("STUDENT".equals(role.get("name").asText())) {
                studentRoleId = role.get("id").asLong();
            }
        }
        mvc.perform(put("/api/roles/" + studentRoleId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Étudiant\",\"permissions\":[\"EVENT_REGISTER\",\"TEST_PERMISSION\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions.length()").value(2));

        mvc.perform(delete("/api/permissions/" + permissionId).header("Authorization", admin))
                .andExpect(status().isConflict());

        // on la détache puis on la supprime
        mvc.perform(put("/api/roles/" + studentRoleId).header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Étudiant\",\"permissions\":[\"EVENT_REGISTER\"]}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/permissions/" + permissionId).header("Authorization", admin))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/permissions/" + permissionId).header("Authorization", admin))
                .andExpect(status().isNotFound());

        // un rôle déjà attribué à des utilisateurs ne peut pas être supprimé
        registerUser("rana@campusflow.tn");
        mvc.perform(delete("/api/roles/" + studentRoleId).header("Authorization", admin))
                .andExpect(status().isConflict());
    }

    // ------------------------------------------------------------------ documentation

    @Test
    void swaggerDocsAreExposedWithoutToken() throws Exception {
        mvc.perform(get("/api/users/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("CampusFlow - User Management Service API"))
                .andExpect(jsonPath("$.paths['/api/users/register']").exists())
                .andExpect(jsonPath("$.paths['/api/users/login']").exists())
                .andExpect(jsonPath("$.paths['/api/users/{id}/roles']").exists());
    }
}
