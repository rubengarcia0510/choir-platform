package com.rubengarcia.choir.transition.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rubengarcia.choir.transition.application.model.TransitionAlternativeCandidate;
import com.rubengarcia.choir.transition.application.port.out.TransitionMovementStepRepository;
import com.rubengarcia.choir.transition.application.port.out.TransitionPlanningPositionRepository;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationPattern;
import com.rubengarcia.choir.transition.domain.TransitionMovementStep;
import com.rubengarcia.choir.transition.domain.TransitionPlanningContext;
import com.rubengarcia.choir.transition.domain.TransitionPlanningPosition;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

@ExtendWith(MockitoExtension.class)
class TransitionAlternativeGenerationServiceImplTests {

    private static final long TRANSITION_ID = 10L;
    private static final long VERSION_ID = 20L;
    private static final long FROM_FORMATION_ID = 30L;
    private static final long TO_FORMATION_ID = 40L;

    private static final TransitionPlanningContext CONTEXT =
            new TransitionPlanningContext(
                    VERSION_ID,
                    TRANSITION_ID,
                    FROM_FORMATION_ID,
                    TO_FORMATION_ID,
                    50L);

    @Mock
    private TransitionPlanningPositionRepository positionRepository;

    @Mock
    private TransitionMovementStepRepository movementStepRepository;

    @InjectMocks
    private TransitionAlternativeGenerationServiceImpl service;

    @Test
    void generatesAndRanksSimultaneousAndSequentialAlternatives() {
        stubValidData(
                validPositions(),
                List.of(step(1L, 1), step(2L, 1)));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .assertNext(candidates -> {
                    assertThat(candidates).hasSize(2);

                    assertThat(candidates.get(0).alternative().pattern())
                            .isEqualTo(TransitionCoordinationPattern.SIMULTANEOUS);

                    assertThat(candidates.get(0).alternative().metrics().groupCount())
                            .isEqualTo(1);

                    assertThat(candidates.get(1).alternative().pattern())
                            .isEqualTo(TransitionCoordinationPattern.SEQUENTIAL);

                    assertThat(candidates.get(1).alternative().metrics().groupCount())
                            .isEqualTo(2);
                })
                .verifyComplete();
    }

    @Test
    void preservesMultipleMovementReferencesForTheSameSinger() {
        List<TransitionMovementStep> steps = List.of(
                step(1L, 1),
                step(1L, 2),
                step(2L, 1));

        stubValidData(validPositions(), steps);

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .assertNext(candidates -> {
                    var sequential = candidates.stream()
                            .filter(candidate -> candidate.alternative().pattern()
                                    == TransitionCoordinationPattern.SEQUENTIAL)
                            .findFirst()
                            .orElseThrow()
                            .alternative();

                    assertThat(sequential.metrics().movementCount()).isEqualTo(3);

                    assertThat(sequential.groups())
                            .extracting(group -> group.movements().getFirst())
                            .extracting(
                                    movement -> movement.singerId(),
                                    movement -> movement.sequenceNumber())
                            .containsExactly(
                                    org.assertj.core.groups.Tuple.tuple(1L, 1),
                                    org.assertj.core.groups.Tuple.tuple(1L, 2),
                                    org.assertj.core.groups.Tuple.tuple(2L, 1));
                })
                .verifyComplete();
    }

    @Test
    void keepsEveryGeometryAssessmentNotEvaluable() {
        stubValidData(
                validPositions(),
                List.of(step(1L, 1), step(2L, 1)));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .assertNext(candidates -> {
                    assertThat(candidates)
                            .extracting(TransitionAlternativeCandidate::geometryAssessment)
                            .allSatisfy(assessment ->
                                    assertThat(assessment.evaluability())
                                            .isEqualTo(
                                                    TransitionAlternativeEvaluability.NOT_EVALUABLE));
                })
                .verifyComplete();
    }

    @Test
    void evaluatesAllArtisticCriteriaForEveryGeneratedAlternative() {
        stubValidData(validPositions(), List.of(step(1L, 1), step(2L, 1)));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .assertNext(candidates -> {
                    assertThat(candidates).hasSize(2);
                    assertThat(candidates).allSatisfy(candidate -> {
                        var assessment = candidate.artisticAssessment();
                        assertThat(assessment.alternative()).isSameAs(candidate.alternative());
                        assertThat(assessment.criteria())
                                .extracting(metric -> metric.criterion())
                                .containsExactly(
                                        com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion.DISTANCE,
                                        com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion.CROSSINGS,
                                        com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion.COMPACTNESS,
                                        com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion.SECTION_CONTINUITY);
                        assertThat(assessment.criteria()).allSatisfy(metric -> {
                            assertThat(metric.evaluability())
                                    .isEqualTo(com.rubengarcia.choir.transition.domain.TransitionArtisticMetricEvaluability.NOT_EVALUABLE);
                            assertThat(metric.value()).isEmpty();
                            assertThat(metric.unit()).isEmpty();
                            var expectedReason = switch (metric.criterion()) {
                                case DISTANCE -> com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES;
                                case CROSSINGS -> com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED;
                                case COMPACTNESS -> com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING;
                                case SECTION_CONTINUITY -> com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING;
                            };
                            assertThat(metric.reason()).contains(expectedReason);
                        });
                    });
                })
                .verifyComplete();
    }

    @Test
    void returnsAnEmptyListWhenThereAreNoMovementSteps() {
        stubValidData(List.of(), List.of());

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .expectNext(List.of())
                .verifyComplete();
    }

    @Test
    void rejectsNonPositiveTransitionIdentifiers() {
        StepVerifier.create(service.generate(0, VERSION_ID))
                .expectError(ResponseStatusException.class)
                .verify();

        StepVerifier.create(service.generate(TRANSITION_ID, 0))
                .expectError(ResponseStatusException.class)
                .verify();
    }

    @Test
    void rejectsContextThatDoesNotMatchRequestedTransition() {
        TransitionPlanningContext otherTransition =
                new TransitionPlanningContext(
                        VERSION_ID,
                        TRANSITION_ID + 1,
                        FROM_FORMATION_ID,
                        TO_FORMATION_ID,
                        50L);

        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(otherTransition));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .expectError(ResponseStatusException.class)
                .verify();

        verify(positionRepository, never())
                .findByTransitionVersionId(any(Long.class));

        verify(movementStepRepository, never())
                .findByTransitionVersionId(any(Long.class));
    }

    @Test
    void rejectsContextWithInvalidFormationSnapshots() {
        TransitionPlanningContext invalidContext =
                new TransitionPlanningContext(
                        VERSION_ID,
                        TRANSITION_ID,
                        FROM_FORMATION_ID,
                        FROM_FORMATION_ID,
                        50L);

        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(invalidContext));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .expectError(ResponseStatusException.class)
                .verify();

        verify(positionRepository, never())
                .findByTransitionVersionId(any(Long.class));
    }

    @Test
    void propagatesPlanningContextRepositoryErrors() {
        RuntimeException repositoryError =
                new RuntimeException("Planning context unavailable");

        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.error(repositoryError));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .expectErrorMatches(error -> error == repositoryError)
                .verify();
    }

    @Test
    void returnsImmutableCandidates() {
        stubValidData(
                validPositions(),
                List.of(step(1L, 1), step(2L, 1)));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .assertNext(candidates ->
                        assertThatThrownBy(() ->
                                candidates.add(candidates.getFirst()))
                                .isInstanceOf(UnsupportedOperationException.class))
                .verifyComplete();
    }

    @Test
    void doesNotPersistMovementStepsOrAlternatives() {
        stubValidData(
                validPositions(),
                List.of(step(1L, 1), step(2L, 1)));

        StepVerifier.create(service.generate(TRANSITION_ID, VERSION_ID))
                .expectNextCount(1)
                .verifyComplete();

        verify(movementStepRepository, never())
                .replaceForDraftVersion(any(), anyList());
    }

    private void stubValidData(
            List<TransitionPlanningPosition> positions,
            List<TransitionMovementStep> steps) {

        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(CONTEXT));

        when(positionRepository.findByTransitionVersionId(VERSION_ID))
                .thenReturn(Flux.fromIterable(positions));

        when(movementStepRepository.findByTransitionVersionId(VERSION_ID))
                .thenReturn(Flux.fromIterable(steps));
    }

    private List<TransitionPlanningPosition> validPositions() {
        return List.of(
                position("FROM", FROM_FORMATION_ID, 1L, "0", "0"),
                position("TO", TO_FORMATION_ID, 1L, "1", "0"),
                position("FROM", FROM_FORMATION_ID, 2L, "0", "2"),
                position("TO", TO_FORMATION_ID, 2L, "1", "2"));
    }

    private TransitionPlanningPosition position(
            String stage,
            long formationVersionId,
            long singerId,
            String x,
            String y) {

        return new TransitionPlanningPosition(
                VERSION_ID,
                stage,
                formationVersionId,
                singerId,
                "Singer " + singerId,
                null,
                null,
                null,
                null,
                null,
                new BigDecimal(x),
                new BigDecimal(y));
    }

    private TransitionMovementStep step(long singerId, int sequenceNumber) {
        return new TransitionMovementStep(
                TRANSITION_ID,
                VERSION_ID,
                FROM_FORMATION_ID,
                TO_FORMATION_ID,
                singerId,
                sequenceNumber,
                OffsetDateTime.parse(
                        "2026-11-29T10:00:00Z").plusMinutes(sequenceNumber - 1),
                "move");
    }
}
