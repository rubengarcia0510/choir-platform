package com.rubengarcia.choir.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest
@AutoConfigureWebTestClient
@TestConstructor(autowireMode = TestConstructor.AutowireMode.ALL)
class TransitionAlternativeControllerTests {

    private static final String PASSWORD = "Transition-Alternatives-Test-2026!";

    private final WebTestClient web;
    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final ArrayList<Long> choirIds = new ArrayList<>();
    private final ArrayList<Long> directorIds = new ArrayList<>();

    TransitionAlternativeControllerTests(
            WebTestClient web,
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder) {
        this.web = web;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
    }

    @AfterEach
    void cleanup() {
        for (Long choirId : choirIds) {
            jdbc.update("""
                    DELETE FROM transition_movement_steps
                    WHERE choir_id = ?
                    """, choirId);
            jdbc.update("""
                    DELETE FROM transition_versions
                    WHERE transition_id IN (
                        SELECT id FROM transitions WHERE choir_id = ?)
                    """, choirId);
            jdbc.update("DELETE FROM transitions WHERE choir_id = ?", choirId);
            jdbc.update("""
                    DELETE FROM formation_positions
                    WHERE formation_version_id IN (
                        SELECT fv.id
                        FROM formation_versions fv
                        JOIN formations f ON f.id = fv.formation_id
                        WHERE f.choir_id = ?)
                    """, choirId);
            jdbc.update("""
                    DELETE FROM formation_versions
                    WHERE formation_id IN (
                        SELECT id FROM formations WHERE choir_id = ?)
                    """, choirId);
            jdbc.update("DELETE FROM formations WHERE choir_id = ?", choirId);
            jdbc.update("DELETE FROM singers WHERE choir_id = ?", choirId);
            jdbc.update("""
                    DELETE FROM concert_repertoire
                    WHERE concert_id IN (
                        SELECT id FROM concerts WHERE choir_id = ?)
                    """, choirId);
            jdbc.update("DELETE FROM concerts WHERE choir_id = ?", choirId);
            jdbc.update("DELETE FROM repertoire_items WHERE choir_id = ?", choirId);
            jdbc.update("DELETE FROM choirs WHERE id = ?", choirId);
        }
        for (Long directorId : directorIds) {
            jdbc.update("DELETE FROM directors WHERE id = ?", directorId);
        }
        choirIds.clear();
        directorIds.clear();
    }

    @Test
    void unauthenticatedRequestIsRejected() {
        web.get()
                .uri("/api/choirs/1/transitions/1/versions/1/alternatives?concertId=1")
                .exchange()
                .expectStatus().isUnauthorized();
    }

    @Test
    void ownerReceivesBothAlternativesWithExplicitStructuralFallback() {
        Fixture fixture = fixture("owner");
        Session session = login(fixture.email());

        web.get()
                .uri(path(fixture))
                .cookie("SESSION", session.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<
                        java.util.List<Map<String, Object>>>() {})
                .value(results -> {
                    assertThat(results).hasSize(2);
                    for (Map<String, Object> result : results) {
                        assertThat(result).containsKeys("candidate", "rankingExplanation");

                        Map<String, Object> candidate = (Map<String, Object>) result.get("candidate");
                        assertThat(candidate).containsKeys(
                                "alternative", "geometryAssessment", "artisticAssessment");

                        Map<String, Object> alternative = (Map<String, Object>) candidate.get("alternative");
                        assertThat(alternative).containsKeys("pattern", "groups", "evaluability");
                        assertThat(alternative.get("pattern")).isIn("SIMULTANEOUS", "SEQUENTIAL");
                        assertThat(alternative.get("groups")).isInstanceOf(java.util.List.class);

                        Map<String, Object> geometry = (Map<String, Object>) candidate.get("geometryAssessment");
                        assertThat(geometry).containsKeys(
                                "pattern", "metrics", "preliminaryCrossings",
                                "geometryIssues", "evaluability");
                        assertThat(geometry.get("metrics")).isInstanceOf(Map.class);
                        assertThat(geometry.get("preliminaryCrossings"))
                                .isInstanceOf(java.util.List.class);
                        assertThat(geometry.get("geometryIssues"))
                                .isInstanceOf(java.util.List.class);

                        Map<String, Object> artistic = (Map<String, Object>) candidate.get("artisticAssessment");
                        assertThat(artistic).containsKeys("alternative", "criteria");
                        java.util.List<?> artisticCriteria =
                                (java.util.List<?>) artistic.get("criteria");
                        assertThat(artisticCriteria).hasSize(4);
                        java.util.List<String> artisticNames = new ArrayList<>();
                        for (Object item : artisticCriteria) {
                            Map<?, ?> criterion = (Map<?, ?>) item;
                            String name = (String) criterion.get("criterion");
                            artisticNames.add(name);
                            assertThat(criterion.get("evaluability")).isEqualTo("NOT_EVALUABLE");
                            assertThat(criterion.get("reason")).isEqualTo(reasonFor(name));
                            assertThat(criterion.get("value")).isNull();
                            assertThat(criterion.get("unit")).isNull();
                        }
                        assertThat(artisticNames).containsExactlyInAnyOrder(
                                "DISTANCE", "CROSSINGS", "COMPACTNESS", "SECTION_CONTINUITY");

                        Map<?, ?> explanation = (Map<?, ?>) result.get("rankingExplanation");
                        assertThat(explanation.get("mode")).isEqualTo("STRUCTURAL_FALLBACK");
                        assertThat(explanation.get("fallbackReason"))
                                .isEqualTo("NO_COMPARABLE_EVALUABLE_METRICS");
                        assertThat((String) explanation.get("summary")).isNotBlank();

                        Map<String, Object> preferences = (Map<String, Object>) explanation.get("preferences");
                        assertThat(preferences).containsEntry("distance", 25)
                                .containsEntry("crossings", 25)
                                .containsEntry("compactness", 25)
                                .containsEntry("sectionContinuity", 25);

                        java.util.List<?> explanations =
                                (java.util.List<?>) explanation.get("criteria");
                        assertThat(explanations).hasSize(4);
                        java.util.List<String> explanationNames = new ArrayList<>();
                        for (Object item : explanations) {
                            Map<?, ?> criterion = (Map<?, ?>) item;
                            String name = (String) criterion.get("criterion");
                            explanationNames.add(name);
                            assertThat(criterion.get("configuredWeight")).isEqualTo(25);
                            assertThat(criterion.get("evaluability")).isEqualTo("NOT_EVALUABLE");
                            assertThat(criterion.get("reason")).isEqualTo(reasonFor(name));
                            assertThat(criterion.get("applied")).isEqualTo(false);
                            assertThat((String) criterion.get("explanation")).isNotBlank();
                        }
                        assertThat(explanationNames).containsExactlyInAnyOrder(
                                "DISTANCE", "CROSSINGS", "COMPACTNESS", "SECTION_CONTINUITY");
                    }
                });
    }

    private String reasonFor(String criterion) {
        return switch (criterion) {
            case "DISTANCE" -> "COMMON_TO_ALL_ALTERNATIVES";
            case "CROSSINGS" -> "REAL_TRAJECTORIES_NOT_DEFINED";
            case "COMPACTNESS" -> "FUNCTIONAL_DEFINITION_MISSING";
            case "SECTION_CONTINUITY" -> "SECTION_CONTINUITY_RULE_MISSING";
            default -> throw new AssertionError("Criterio artístico inesperado: " + criterion);
        };
    }

    @Test
    void directorCannotUseConcertThatDoesNotContainTheTransitionWork() {
        Fixture fixture = fixture("wrong-concert");
        Session session = login(fixture.email());

        jdbc.update("""
                INSERT INTO concerts (choir_id, title, status)
                VALUES (?, ?, 'PLANNED')
                """, fixture.choirId(), "Other concert " + UUID.randomUUID());

        Long otherConcertId = jdbc.queryForObject("""
                SELECT id FROM concerts
                WHERE choir_id = ? AND title LIKE 'Other concert %'
                ORDER BY id DESC LIMIT 1
                """, Long.class, fixture.choirId());

        web.get()
                .uri(path(fixture.choirId(), otherConcertId,
                        fixture.transitionId(), fixture.transitionVersionId()))
                .cookie("SESSION", session.id())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void directorCannotAccessAnotherDirectorsTransitionAlternatives() {
        Fixture owner = fixture("owner");
        Fixture other = fixture("other");
        Session otherSession = login(other.email());

        web.get()
                .uri(path(owner))
                .cookie("SESSION", otherSession.id())
                .exchange()
                .expectStatus().isNotFound();
    }

    private Fixture fixture(String suffix) {
        String unique = suffix + "-" + UUID.randomUUID();
        String email = unique + "@example.test";

        jdbc.update("""
                INSERT INTO directors
                    (display_name, email, password_hash, email_verified)
                VALUES (?, ?, ?, TRUE)
                """,
                "Director " + unique,
                email,
                passwordEncoder.encode(PASSWORD));

        Long directorId = jdbc.queryForObject(
                "SELECT id FROM directors WHERE email = ?",
                Long.class,
                email);
        directorIds.add(directorId);

        jdbc.update(
                "INSERT INTO choirs (director_id, name) VALUES (?, ?)",
                directorId,
                "Choir " + unique);

        Long choirId = jdbc.queryForObject(
                "SELECT id FROM choirs WHERE director_id = ?",
                Long.class,
                directorId);
        choirIds.add(choirId);

        jdbc.update("""
                INSERT INTO concerts (choir_id, title, status)
                VALUES (?, ?, 'PLANNED')
                """, choirId, "Concert " + unique);

        Long concertId = jdbc.queryForObject(
                "SELECT id FROM concerts WHERE choir_id = ?",
                Long.class,
                choirId);

        jdbc.update("""
                INSERT INTO repertoire_items (choir_id, title)
                VALUES (?, ?)
                """, choirId, "Work " + unique);

        Long workId = jdbc.queryForObject(
                "SELECT id FROM repertoire_items WHERE choir_id = ?",
                Long.class,
                choirId);

        jdbc.update("""
                INSERT INTO concert_repertoire
                    (concert_id, repertoire_item_id, order_index)
                VALUES (?, ?, 0)
                """, concertId, workId);

        long singerOne = insertSinger(choirId, "Singer one " + unique);
        long singerTwo = insertSinger(choirId, "Singer two " + unique);

        long fromFormation = insertFormation(
                choirId, concertId, workId, "From " + unique);
        long toFormation = insertFormation(
                choirId, concertId, workId, "To " + unique);

        long fromVersion = insertFormationVersion(fromFormation);
        long toVersion = insertFormationVersion(toFormation);

        insertPosition(fromVersion, singerOne);
        insertPosition(fromVersion, singerTwo);
        insertPosition(toVersion, singerOne);
        insertPosition(toVersion, singerTwo);

        jdbc.update("""
                INSERT INTO transitions (choir_id, name)
                VALUES (?, ?)
                """, choirId, "Transition " + unique);

        Long transitionId = jdbc.queryForObject("""
                SELECT id FROM transitions
                WHERE choir_id = ? AND name = ?
                """, Long.class, choirId, "Transition " + unique);

        jdbc.update("""
                INSERT INTO transition_versions (
                    transition_id, version_number,
                    from_formation_version_id, to_formation_version_id)
                VALUES (?, 1, ?, ?)
                """, transitionId, fromVersion, toVersion);

        Long transitionVersionId = jdbc.queryForObject("""
                SELECT id FROM transition_versions
                WHERE transition_id = ? AND version_number = 1
                """, Long.class, transitionId);

        insertMovement(choirId, transitionId, transitionVersionId,
                fromVersion, toVersion, singerOne);
        insertMovement(choirId, transitionId, transitionVersionId,
                fromVersion, toVersion, singerTwo);

        return new Fixture(
                email, choirId, concertId, transitionId, transitionVersionId);
    }

    private long insertSinger(long choirId, String name) {
        jdbc.update("""
                INSERT INTO singers (choir_id, display_name, voice_part, active)
                VALUES (?, ?, 'SOPRANO', TRUE)
                """, choirId, name);
        return jdbc.queryForObject("""
                SELECT id FROM singers
                WHERE choir_id = ? AND display_name = ?
                """, Long.class, choirId, name);
    }

    private long insertFormation(
            long choirId, long concertId, long workId, String name) {
        jdbc.update("""
                INSERT INTO formations (
                    choir_id, name, concert_id, repertoire_item_id)
                VALUES (?, ?, ?, ?)
                """, choirId, name, concertId, workId);
        return jdbc.queryForObject("""
                SELECT id FROM formations
                WHERE choir_id = ? AND name = ?
                """, Long.class, choirId, name);
    }

    private long insertFormationVersion(long formationId) {
        jdbc.update("""
                INSERT INTO formation_versions (formation_id, version_number, status)
                VALUES (?, 1, 'DRAFT')
                """, formationId);
        return jdbc.queryForObject("""
                SELECT id FROM formation_versions
                WHERE formation_id = ? AND version_number = 1
                """, Long.class, formationId);
    }

    private void insertPosition(long versionId, long singerId) {
        jdbc.update("""
                INSERT INTO formation_positions (
                    formation_version_id, singer_id, singer_name_snapshot,
                    voice_part_snapshot, position_label, x_coordinate, y_coordinate)
                VALUES (?, ?, ?, 'SOPRANO', 'Test position', 0.10, 0.10)
                """, versionId, singerId, "Singer " + singerId);
    }

    private void insertMovement(
            long choirId,
            long transitionId,
            long transitionVersionId,
            long fromVersion,
            long toVersion,
            long singerId) {
        jdbc.update("""
                INSERT INTO transition_movement_steps (
                    transition_version_id, transition_id,
                    from_formation_version_id, to_formation_version_id,
                    choir_id, singer_id, sequence_number,
                    temporal_reference, action)
                VALUES (?, ?, ?, ?, ?, ?, 1, ?, 'MOVE')
                """,
                transitionVersionId,
                transitionId,
                fromVersion,
                toVersion,
                choirId,
                singerId,
                OffsetDateTime.now(ZoneOffset.UTC));
    }

    private Session login(String email) {
        var csrf = web.get()
                .uri("/api/auth/csrf")
                .exchange()
                .expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<Map<String, String>>() {})
                .returnResult();

        ResponseCookie initial = csrf.getResponseCookies().getFirst("SESSION");
        String token = csrf.getResponseBody().get("token");

        var authenticated = web.post()
                .uri("/api/auth/login")
                .cookie("SESSION", initial.getValue())
                .header("X-CSRF-TOKEN", token)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("email", email, "password", PASSWORD))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .returnResult();

        return new Session(
                authenticated.getResponseCookies().getFirst("SESSION").getValue(),
                token);
    }

    private String path(Fixture fixture) {
        return path(fixture.choirId(), fixture.concertId(),
                fixture.transitionId(), fixture.transitionVersionId());
    }

    private String path(
            long choirId, long concertId, long transitionId, long versionId) {
        return "/api/choirs/" + choirId
                + "/transitions/" + transitionId
                + "/versions/" + versionId
                + "/alternatives?concertId=" + concertId;
    }

    private record Fixture(
            String email,
            long choirId,
            long concertId,
            long transitionId,
            long transitionVersionId) {}

    private record Session(String id, String csrf) {}
}
