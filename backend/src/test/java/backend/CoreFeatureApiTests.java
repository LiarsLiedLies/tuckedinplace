package backend;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CoreFeatureApiTests {

    private static final String PASSWORD = "Password123";
    private static final String SPOT_JSON = """
            {"title":"Quiet Corner","description":"Calm and empty","latitude":10.3,"longitude":123.9,"category":"CAFE","purpose":"STUDY"}""";

    @Autowired
    private MockMvc mvc;

    // ---------- helpers ----------

    private static String uniqueEmail() {
        return "t" + UUID.randomUUID().toString().substring(0, 8) + "@test.com";
    }

    private static String registerJson(String email, String role) {
        return "{\"name\":\"Test User\",\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\",\"role\":\"" + role + "\"}";
    }

    private ResultActions call(MockHttpServletRequestBuilder builder, String token, String json) throws Exception {
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (json != null) builder.contentType(MediaType.APPLICATION_JSON).content(json);
        return mvc.perform(builder);
    }

    private String login(String email, String password) throws Exception {
        String body = call(post("/api/auth/login"), null,
                "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}")
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    /** Registers a new user and returns a valid JWT for them. */
    private String newUserToken(String email) throws Exception {
        call(post("/api/auth/register"), null, registerJson(email, "USER")).andExpect(status().isCreated());
        return login(email, PASSWORD);
    }

    private int createSpot(String token) throws Exception {
        String body = call(post("/api/spots"), token, SPOT_JSON)
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");
        return id.intValue();
    }

    // ---------- accounts ----------

    @Test
    void register_validRequest_returns201() throws Exception {
        call(post("/api/auth/register"), null, registerJson(uniqueEmail(), "USER"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.message").value("Account created successfully"));
    }

    @Test
    void register_duplicateEmail_returns409() throws Exception {
        String email = uniqueEmail();
        call(post("/api/auth/register"), null, registerJson(email, "USER")).andExpect(status().isCreated());
        call(post("/api/auth/register"), null, registerJson(email, "USER"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered"));
    }

    @Test
    void register_invalidInput_returns400() throws Exception {
        call(post("/api/auth/register"), null,
                "{\"name\":\"\",\"email\":\"not-an-email\",\"password\":\"123\",\"role\":\"USER\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void register_asAdmin_returns403() throws Exception {
        call(post("/api/auth/register"), null, registerJson(uniqueEmail(), "ADMIN"))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        String email = uniqueEmail();
        newUserToken(email);
        call(post("/api/auth/login"), null, "{\"email\":\"" + email + "\",\"password\":\"WrongPassword1\"}")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    @Test
    void oldToken_afterPasswordChange_returns401() throws Exception {
        String email = uniqueEmail();
        String oldToken = newUserToken(email);
        call(post("/api/profile/change-password"), oldToken,
                "{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"NewPassword456\",\"confirmPassword\":\"NewPassword456\"}")
                .andExpect(status().isOk());
        call(get("/api/profile"), oldToken, null).andExpect(status().isUnauthorized());
        call(get("/api/profile"), login(email, "NewPassword456"), null).andExpect(status().isOk());
    }

    @Test
    void forgotPassword_whenMailIsNotConfigured_stillReturns200() throws Exception {
        String email = uniqueEmail();
        newUserToken(email);
        call(post("/api/auth/forgot-password"), null, "{\"email\":\"" + email + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("If that email is registered, a reset link has been sent."));
        call(post("/api/auth/forgot-password"), null, "{\"email\":\"nobody@test.com\"}")
                .andExpect(status().isOk());
    }

    // ---------- security ----------

    @Test
    void spots_withoutToken_returns401() throws Exception {
        call(get("/api/spots"), null, null)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void adminEndpoint_asNormalUser_returns403() throws Exception {
        call(get("/api/admin/dashboard"), newUserToken(uniqueEmail()), null)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You do not have permission to do that"));
    }

    @Test
    void unknownRoute_returns404Json() throws Exception {
        call(get("/api/does-not-exist"), newUserToken(uniqueEmail()), null)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Resource not found"));
    }

    // ---------- spots ----------

    @Test
    void createSpot_validRequest_returns201() throws Exception {
        call(post("/api/spots"), newUserToken(uniqueEmail()), SPOT_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Quiet Corner"))
                .andExpect(jsonPath("$.mine").value(true));
    }

    @Test
    void createSpot_blankTitle_returns400() throws Exception {
        call(post("/api/spots"), newUserToken(uniqueEmail()),
                "{\"title\":\"\",\"latitude\":10.3,\"longitude\":123.9,\"category\":\"CAFE\",\"purpose\":\"STUDY\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Title is required"));
    }

    @Test
    void createSpot_whenGeocoderIsDown_stillSavesWithoutAddress() throws Exception {
        // The test configuration points the geocoder at an unreachable port.
        call(post("/api/spots"), newUserToken(uniqueEmail()), SPOT_JSON)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.address").isEmpty());
    }

    @Test
    void editSpot_ofAnotherUser_returns403() throws Exception {
        int id = createSpot(newUserToken(uniqueEmail()));
        call(put("/api/spots/" + id), newUserToken(uniqueEmail()), SPOT_JSON)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only edit your own spots"));
    }

    @Test
    void deleteSpot_ofAnotherUser_returns403() throws Exception {
        int id = createSpot(newUserToken(uniqueEmail()));
        call(delete("/api/spots/" + id), newUserToken(uniqueEmail()), null)
                .andExpect(status().isForbidden());
    }

    @Test
    void getSpot_thatDoesNotExist_returns404() throws Exception {
        call(get("/api/spots/999999"), newUserToken(uniqueEmail()), null)
                .andExpect(status().isNotFound());
    }

    @Test
    void searchSpots_isPaginated() throws Exception {
        String token = newUserToken(uniqueEmail());
        createSpot(token);
        createSpot(token);
        call(get("/api/spots?size=1&page=0"), token, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").isNumber());
    }

    // ---------- ratings ----------

    @Test
    void rateSpot_validRating_updatesAverage() throws Exception {
        int id = createSpot(newUserToken(uniqueEmail()));
        String rater = newUserToken(uniqueEmail());
        call(put("/api/spots/" + id + "/reviews"), rater,
                "{\"quietnessRating\":5,\"comfortRating\":4,\"howItFelt\":\"Very calm\"}")
                .andExpect(status().isOk());
        call(get("/api/spots/" + id), rater, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.avgQuiet").value(5.0))
                .andExpect(jsonPath("$.avgComfort").value(4.0))
                .andExpect(jsonPath("$.reviewCount").value(1));
    }

    @Test
    void rateSpot_outOfRange_returns400() throws Exception {
        int id = createSpot(newUserToken(uniqueEmail()));
        call(put("/api/spots/" + id + "/reviews"), newUserToken(uniqueEmail()),
                "{\"quietnessRating\":9,\"comfortRating\":4}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Quietness rating must be between 1 and 5"));
    }

    @Test
    void rateSpot_ownSpot_returns403() throws Exception {
        String owner = newUserToken(uniqueEmail());
        int id = createSpot(owner);
        call(put("/api/spots/" + id + "/reviews"), owner, "{\"quietnessRating\":5,\"comfortRating\":5}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You cannot rate your own spot"));
    }
}