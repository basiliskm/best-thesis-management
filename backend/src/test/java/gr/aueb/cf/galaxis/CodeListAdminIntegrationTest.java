package gr.aueb.cf.galaxis;

import com.jayway.jsonpath.JsonPath;
import gr.aueb.cf.galaxis.authentication.StandingUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
@TestPropertySource(properties = {
        // Base64 του "a-test-key-that-is-at-least-32-bytes-long!"
        "app.security.secret-key=YS10ZXN0LWtleS10aGF0LWlzLWF0LWxlYXN0LTMyLWJ5dGVzLWxvbmch",
        "app.security.jwt-expiration=600000",
        "app.admin.email=",
        "app.admin.password=",
        "app.storage.upload-dir=build/test-uploads"
})
class CodeListAdminIntegrationTest {
    @Container
    @ServiceConnection
    static final MySQLContainer<?> MYSQL = TestMySql.container();

    @Autowired private MockMvc mockMvc;
    @Autowired private JdbcTemplate jdbc;

    private String admin;

    @BeforeEach
    void logInAsTheStandingAdmin() throws Exception {
        String body = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"admin\", \"password\": \"%s\"}".formatted(StandingUsers.PASSWORD)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        admin = "Bearer " + JsonPath.read(body, "$.token");
    }

    @Test
    void theAdminSeesEveryListAndOnlyTheListsWithoutAnEnumAreEditable() throws Exception {
        String body = mockMvc.perform(get("/api/code-lists").header("Authorization", admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        List<String> codes = JsonPath.read(body, "$[*].code");
        List<String> editable = JsonPath.read(body, "$[?(@.editable == true)].code");
        assertThat(codes).hasSize(14).contains("APP_ROLES", "APPLICATION_STATUS", "CITY", "APPROVAL_STATUS", "COMPANY_SIZE", "SECTOR");
        assertThat(editable).containsExactly("CITY", "COMPANY_SIZE", "EMPLOYMENT_STATUS", "JOB_CATEGORY", "SECTOR");

        // Μια λίστα με enum φαίνεται, αλλά δεν αλλάζει.
        mockMvc.perform(get("/api/code-lists/APP_ROLES/values").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3));
        mockMvc.perform(addValue("APP_ROLES", "Auditor"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CodeListInvalidState"));
        mockMvc.perform(put("/api/code-lists/APP_ROLES/values/%d/deactivate".formatted(valueId("ROLE_CANDIDATE")))
                        .header("Authorization", admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CodeListInvalidState"));
    }

    @Test
    void aNewValueGoesLastWithACodeFromItsNameAndIsOffered() throws Exception {
        String name = unique("Volos");
        long id = idOf(mockMvc.perform(addValue("CITY", name))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ucode").value("CITY_" + name.toUpperCase().replace(' ', '_')))
                .andExpect(jsonPath("$.description").value(name))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.uses").value(0)));
        try {
            String open = mockMvc.perform(get("/api/code-lists/CITY")).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            List<Integer> ids = JsonPath.read(open, "$[*].id");
            assertThat(ids.getLast()).isEqualTo((int) id);
            assertThat(JsonPath.<List<String>>read(open, "$[?(@.id == %d)].description".formatted(id)))
                    .containsExactly(name);

            // Ίδιο όνομα με άλλα κεφαλαία: υπάρχει ήδη.
            mockMvc.perform(addValue("CITY", name.toLowerCase()))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CodeListValueAlreadyExists"));
        } finally {
            jdbc.update("DELETE FROM code_list_values WHERE id = ?", id);
        }
    }

    @Test
    void aGreekNameGetsALatinCode() throws Exception {
        long id = idOf(mockMvc.perform(addValue("CITY", "Βόλος"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ucode").value("CITY_VOLOS"))
                .andExpect(jsonPath("$.description").value("Βόλος")));
        jdbc.update("DELETE FROM code_list_values WHERE id = ?", id);
    }

    @Test
    void aCityGetsAGreekNameAndAPlaceAndACategoryAnIcon() throws Exception {
        String name = unique("Kozani");
        long city = idOf(mockMvc.perform(post("/api/code-lists/CITY/values").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"%s\", \"descriptionEl\": \"Κοζάνη\", \"mapX\": 170, \"mapY\": 110}"
                                .formatted(name)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.descriptionEl").value("Κοζάνη"))
                .andExpect(jsonPath("$.mapX").value(170))
                .andExpect(jsonPath("$.mapY").value(110)));
        long category = idOf(mockMvc.perform(post("/api/code-lists/JOB_CATEGORY/values").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\": \"%s\", \"icon\": \"gamepad\"}".formatted(unique("Games"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.icon").value("gamepad")));
        try {
            String open = mockMvc.perform(get("/api/code-lists/CITY")).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<String>>read(open, "$[?(@.id == %d)].descriptionEl".formatted(city)))
                    .containsExactly("Κοζάνη");
            String categories = mockMvc.perform(get("/api/categories")).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<String>>read(categories, "$[?(@.id == %d)].icon".formatted(category)))
                    .containsExactly("gamepad");

            // Μισή θέση, θέση έξω από τον χάρτη, εικονίδιο με κεφαλαία: 400.
            for (String bad : List.of("\"mapX\": 100", "\"mapX\": 401, \"mapY\": 10", "\"icon\": \"Game Pad\"")) {
                mockMvc.perform(put("/api/code-lists/CITY/values/" + city).header("Authorization", admin)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"description\": \"%s\", %s}".formatted(name, bad)))
                        .andExpect(status().isBadRequest());
            }
        } finally {
            jdbc.update("DELETE FROM code_list_values WHERE id IN (?, ?)", city, category);
        }
    }

    @Test
    void aRenameKeepsTheCode() throws Exception {
        long id = idOf(mockMvc.perform(addValue("CITY", unique("Chania"))).andExpect(status().isCreated()));
        try {
            String ucode = jdbc.queryForObject("SELECT ucode FROM code_list_values WHERE id = ?", String.class, id);
            String renamed = unique("Kalamata");

            mockMvc.perform(put("/api/code-lists/CITY/values/" + id).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"description\": \"  %s \"}".formatted(renamed)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ucode").value(ucode))
                    .andExpect(jsonPath("$.description").value(renamed));

            // Το όνομα μιας άλλης τιμής της λίστας δεν το παίρνει.
            mockMvc.perform(put("/api/code-lists/CITY/values/" + id).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"description\": \"athens\"}"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CodeListValueAlreadyExists"));
            // Τιμή άλλης λίστας μέσα από το URL αυτής: δεν βρίσκεται.
            mockMvc.perform(put("/api/code-lists/CITY/values/" + valueId("EMP_STUDENT")).header("Authorization", admin)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"description\": \"Student\"}"))
                    .andExpect(status().isNotFound());
        } finally {
            jdbc.update("DELETE FROM code_list_values WHERE id = ?", id);
        }
    }

    @Test
    void theNewOrderNeedsEveryValueOnce() throws Exception {
        List<Long> before = jdbc.queryForList(
                "SELECT id FROM code_list_values WHERE cl_code = 'CITY' ORDER BY display_order, description", Long.class);
        List<Long> reversed = new ArrayList<>(before);
        Collections.reverse(reversed);
        try {
            String body = mockMvc.perform(order("CITY", reversed)).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<Integer>>read(body, "$[*].id")).containsExactlyElementsOf(
                    reversed.stream().map(Long::intValue).toList());
            assertThat(jdbc.queryForList("SELECT id FROM code_list_values WHERE cl_code = 'CITY' ORDER BY display_order",
                    Long.class)).containsExactlyElementsOf(reversed);

            mockMvc.perform(order("CITY", reversed.subList(1, reversed.size())))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("CodeListOrderInvalidArgument"));
            List<Long> foreign = new ArrayList<>(reversed);
            foreign.set(0, valueId("EMP_STUDENT"));
            mockMvc.perform(order("CITY", foreign)).andExpect(status().isBadRequest());
        } finally {
            mockMvc.perform(order("CITY", before)).andExpect(status().isOk());
        }
    }

    @Test
    void aUsedValueIsOnlyDeactivatedAndAnUnusedOneIsDeleted() throws Exception {
        long used = idOf(mockMvc.perform(addValue("CITY", unique("Rhodes"))).andExpect(status().isCreated()));
        long unused = idOf(mockMvc.perform(addValue("CITY", unique("Corfu"))).andExpect(status().isCreated()));
        String company = unique("Company in Rhodes");
        jdbc.update("INSERT INTO companies (name, city_id) VALUES (?, ?)", company, used);
        try {
            String values = mockMvc.perform(get("/api/code-lists/CITY/values").header("Authorization", admin))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(JsonPath.<List<Integer>>read(values, "$[?(@.id == %d)].uses".formatted(used))).containsExactly(1);
            assertThat(JsonPath.<List<Integer>>read(values, "$[?(@.id == %d)].uses".formatted(unused))).containsExactly(0);

            mockMvc.perform(delete("/api/code-lists/CITY/values/" + used).header("Authorization", admin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CodeListValueInvalidState"));

            mockMvc.perform(put("/api/code-lists/CITY/values/%d/deactivate".formatted(used)).header("Authorization", admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(false));
            // Δεν προσφέρεται πια για επιλογή· η εταιρεία την κρατά.
            assertThat(JsonPath.<List<Integer>>read(mockMvc.perform(get("/api/code-lists/CITY"))
                    .andReturn().getResponse().getContentAsString(), "$[*].id")).doesNotContain((int) used);
            assertThat(jdbc.queryForObject("SELECT city_id FROM companies WHERE name = ?", Long.class, company))
                    .isEqualTo(used);

            mockMvc.perform(put("/api/code-lists/CITY/values/%d/activate".formatted(used)).header("Authorization", admin))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.active").value(true));

            mockMvc.perform(delete("/api/code-lists/CITY/values/" + unused).header("Authorization", admin))
                    .andExpect(status().isNoContent());
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM code_list_values WHERE id = ?", Integer.class, unused))
                    .isZero();
        } finally {
            jdbc.update("DELETE FROM companies WHERE name = ?", company);
            jdbc.update("DELETE FROM code_list_values WHERE id IN (?, ?)", used, unused);
        }
    }

    @Test
    void theLastActiveValueOfAListStays() throws Exception {
        long athens = valueId("CITY_ATHENS");
        List<Long> others = jdbc.queryForList(
                "SELECT id FROM code_list_values WHERE cl_code = 'CITY' AND active = 1 AND id <> ?", Long.class, athens);
        try {
            for (Long id : others) {
                mockMvc.perform(put("/api/code-lists/CITY/values/%d/deactivate".formatted(id)).header("Authorization", admin))
                        .andExpect(status().isOk());
            }
            mockMvc.perform(put("/api/code-lists/CITY/values/%d/deactivate".formatted(athens)).header("Authorization", admin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CodeListLastValueInvalidState"));
            mockMvc.perform(delete("/api/code-lists/CITY/values/" + athens).header("Authorization", admin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("CodeListLastValueInvalidState"));
        } finally {
            for (Long id : others) {
                jdbc.update("UPDATE code_list_values SET active = 1 WHERE id = ?", id);
            }
        }
    }

    // βοηθητικά

    private static String unique(String name) {
        return name + " " + UUID.randomUUID().toString().substring(0, 6).replaceAll("[^a-z]", "x");
    }

    private RequestBuilder addValue(String list, String name) {
        return post("/api/code-lists/%s/values".formatted(list)).header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"description\": \"%s\"}".formatted(name));
    }

    private RequestBuilder order(String list, List<Long> ids) {
        return put("/api/code-lists/%s/order".formatted(list)).header("Authorization", admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"valueIds\": " + ids + "}");
    }

    private static long idOf(ResultActions result) throws Exception {
        return ((Number) JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }

    private long valueId(String ucode) {
        return jdbc.queryForObject("SELECT id FROM code_list_values WHERE ucode = ?", Long.class, ucode);
    }
}
