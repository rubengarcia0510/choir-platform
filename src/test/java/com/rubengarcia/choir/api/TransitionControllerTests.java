package com.rubengarcia.choir.api;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseCookie;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestConstructor;
import org.springframework.test.web.reactive.server.EntityExchangeResult;
import org.springframework.test.web.reactive.server.WebTestClient;

import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@AutoConfigureWebTestClient
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TransitionControllerTests {

    private static final String PASSWORD = "Transition-Test-Password-2026!";

    private final WebTestClient webTestClient;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;

    private Long firstDirectorId;
    private Long secondDirectorId;

    TransitionControllerTests(
            WebTestClient webTestClient,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            ObjectMapper objectMapper) {
        this.webTestClient = webTestClient;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
    }

    @AfterEach
    void cleanup() {
        cleanupDirector(firstDirectorId);
        cleanupDirector(secondDirectorId);
        firstDirectorId = null;
        secondDirectorId = null;
    }

    @Test
    void unauthenticatedRequestIsRejected() {
        webTestClient.get()
                .uri("/api/choirs/1/transitions")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void directorCanListOwnTransitions() throws Exception {
        Director director = createDirector("Owner");
        Session session = login(director.email());
        Long choirId = createChoir(session, "Coro transiciones");

        jdbcTemplate.update("""
                INSERT INTO transitions (choir_id, name, description)
                VALUES (?, ?, ?), (?, ?, ?)
                """,
                choirId, "Entrada", "Movimiento inicial",
                choirId, "Salida", "Movimiento final");

        webTestClient.get()
                .uri("/api/choirs/{choirId}/transitions", choirId)
                .cookie("SESSION", session.sessionId())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].name").isEqualTo("Entrada")
                .jsonPath("$[0].description").isEqualTo("Movimiento inicial")
                .jsonPath("$[0].id").isNumber()
                .jsonPath("$[0].length()").isEqualTo(3)
                .jsonPath("$[1].name").isEqualTo("Salida")
                .jsonPath("$[1].description").isEqualTo("Movimiento final")
                .jsonPath("$[1].id").isNumber();
    }

    @Test
    void directorCannotListAnotherDirectorsTransitions() throws Exception {
        Director owner = createDirector("Owner");
        Director other = createDirector("Other");
        Session ownerSession = login(owner.email());
        Session otherSession = login(other.email());

        Long choirId = createChoir(ownerSession, "Coro privado");

        jdbcTemplate.update("""
                INSERT INTO transitions (choir_id, name, description)
                VALUES (?, ?, ?)
                """, choirId, "Transición privada", "No debe exponerse");

        webTestClient.get()
                .uri("/api/choirs/{choirId}/transitions", choirId)
                .cookie("SESSION", otherSession.sessionId())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void directorReceivesEmptyListWhenChoirHasNoTransitions() throws Exception {
        Director director = createDirector("Empty");
        Session session = login(director.email());
        Long choirId = createChoir(session, "Coro sin transiciones");

        webTestClient.get()
                .uri("/api/choirs/{choirId}/transitions", choirId)
                .cookie("SESSION", session.sessionId())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$").isArray()
                .jsonPath("$").isEmpty();
    }

    private Director createDirector(String label) {
        String unique = UUID.randomUUID().toString();
        String email = label.toLowerCase() + "-" + unique + "@example.test";

        jdbcTemplate.update("""
                INSERT INTO directors
                    (display_name, email, password_hash, email_verified)
                VALUES (?, ?, ?, TRUE)
                """,
                "Director " + label + " " + unique,
                email,
                passwordEncoder.encode(PASSWORD));

        Long id = jdbcTemplate.queryForObject(
                "SELECT id FROM directors WHERE email = ?",
                Long.class,
                email);
        assertNotNull(id);

        if (firstDirectorId == null) {
            firstDirectorId = id;
        } else {
            secondDirectorId = id;
        }

        return new Director(id, email);
    }

    private Long createChoir(Session session, String name) throws Exception {
        String response = webTestClient.post()
                .uri("/api/choirs")
                .cookie("SESSION", session.sessionId())
                .header("X-CSRF-TOKEN", session.csrfToken())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name, "description", ""))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(String.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(response);
        Map<String, Object> created = objectMapper.readValue(
                response, new tools.jackson.core.type.TypeReference<>() {});
        return ((Number) created.get("id")).longValue();
    }

    private Session login(String email) throws Exception {
        EntityExchangeResult<Map<String, String>> csrfResult = webTestClient.get()
                .uri("/api/auth/csrf")
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<Map<String, String>>() {})
                .returnResult();

        ResponseCookie initialCookie =
                csrfResult.getResponseCookies().getFirst("SESSION");
        assertNotNull(initialCookie);

        String csrfToken = csrfResult.getResponseBody().get("token");
        assertNotNull(csrfToken);

        EntityExchangeResult<String> loginResult = webTestClient.post()
                .uri("/api/auth/login")
                .cookie("SESSION", initialCookie.getValue())
                .header("X-CSRF-TOKEN", csrfToken)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(objectMapper.writeValueAsString(Map.of(
                        "email", email,
                        "password", PASSWORD)))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult();

        ResponseCookie authenticatedCookie =
                loginResult.getResponseCookies().getFirst("SESSION");
        assertNotNull(authenticatedCookie);

        return new Session(authenticatedCookie.getValue(), csrfToken);
    }

    private void cleanupDirector(Long directorId) {
        if (directorId == null) {
            return;
        }

        jdbcTemplate.update("""
                DELETE FROM transitions
                WHERE choir_id IN (
                    SELECT id FROM choirs WHERE director_id = ?
                )
                """, directorId);

        jdbcTemplate.update(
                "DELETE FROM choirs WHERE director_id = ?", directorId);
        jdbcTemplate.update(
                "DELETE FROM directors WHERE id = ?", directorId);
    }

    private record Director(Long id, String email) {}
    private record Session(String sessionId, String csrfToken) {}
}
