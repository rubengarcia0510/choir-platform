package com.rubengarcia.choir.transition.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rubengarcia.choir.service.ResourceAuthorizationService;
import com.rubengarcia.choir.transition.application.port.out.TransitionPlanningPositionRepository;
import com.rubengarcia.choir.transition.domain.ConcertOptimizationPreferences;
import com.rubengarcia.choir.transition.domain.TransitionPlanningContext;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import com.rubengarcia.choir.transition.application.model.TransitionAlternativeCandidate;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricAssessment;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricCriterion;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricEvaluability;
import com.rubengarcia.choir.transition.domain.TransitionArtisticMetricNonEvaluabilityReason;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternative;
import java.util.Optional;

@ExtendWith(MockitoExtension.class)
class TransitionAlternativeRankingServiceTests {

    private static final String EMAIL = "director@example.com";
    private static final long CHOIR_ID = 10L;
    private static final long CONCERT_ID = 20L;
    private static final long TRANSITION_ID = 30L;
    private static final long VERSION_ID = 40L;
    private static final long REPERTOIRE_ITEM_ID = 50L;

    private static final TransitionPlanningContext CONTEXT =
            new TransitionPlanningContext(
                    VERSION_ID,
                    TRANSITION_ID,
                    60L,
                    70L,
                    REPERTOIRE_ITEM_ID);

    @Mock
    private ResourceAuthorizationService authorizationService;

    @Mock
    private TransitionPlanningPositionRepository positionRepository;

    @Mock
    private ConcertOptimizationPreferencesService preferencesService;

    @Mock
    private TransitionAlternativeGenerationService generationService;

    @InjectMocks
    private TransitionAlternativeRankingService service;

    @Test
    void authorizesResourcesAndReturnsGeneratedAlternativesWithPreferences() {
        ConcertOptimizationPreferences preferences =
                ConcertOptimizationPreferences.defaults();

        when(authorizationService.requireOwnedTransitionVersion(
                EMAIL, CHOIR_ID, VERSION_ID))
                .thenReturn(Mono.empty());
        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(CONTEXT));
        when(authorizationService.requireOwnedConcertWork(
                EMAIL, CHOIR_ID, CONCERT_ID, REPERTOIRE_ITEM_ID))
                .thenReturn(Mono.empty());
        when(preferencesService.get(EMAIL, CHOIR_ID, CONCERT_ID))
                .thenReturn(Mono.just(preferences));
        when(generationService.generate(TRANSITION_ID, VERSION_ID))
                .thenReturn(Mono.just(List.of()));

        StepVerifier.create(service.generate(
                        EMAIL,
                        CHOIR_ID,
                        CONCERT_ID,
                        TRANSITION_ID,
                        VERSION_ID))
                .assertNext(results -> assertThat(results).isEmpty())
                .verifyComplete();

        verify(authorizationService).requireOwnedTransitionVersion(
                EMAIL, CHOIR_ID, VERSION_ID);
        verify(positionRepository).findPlanningContext(VERSION_ID);
        verify(authorizationService).requireOwnedConcertWork(
                EMAIL, CHOIR_ID, CONCERT_ID, REPERTOIRE_ITEM_ID);
        verify(preferencesService).get(EMAIL, CHOIR_ID, CONCERT_ID);
        verify(generationService).generate(TRANSITION_ID, VERSION_ID);
    }

    @Test
    void doesNotGenerateAlternativesWhenConcertDoesNotOwnTheWork() {
        RuntimeException authorizationError =
                new RuntimeException("Concert work authorization failed");

        when(authorizationService.requireOwnedTransitionVersion(
                EMAIL, CHOIR_ID, VERSION_ID))
                .thenReturn(Mono.empty());
        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(CONTEXT));
        when(authorizationService.requireOwnedConcertWork(
                EMAIL, CHOIR_ID, CONCERT_ID, REPERTOIRE_ITEM_ID))
                .thenReturn(Mono.error(authorizationError));

        StepVerifier.create(service.generate(
                        EMAIL,
                        CHOIR_ID,
                        CONCERT_ID,
                        TRANSITION_ID,
                        VERSION_ID))
                .expectErrorMatches(error -> error == authorizationError)
                .verify();

        verify(preferencesService, never())
                .get(EMAIL, CHOIR_ID, CONCERT_ID);
        verify(generationService, never())
                .generate(TRANSITION_ID, VERSION_ID);
    }

    @Test
    void rejectsContextForAnotherTransition() {
        TransitionPlanningContext otherTransition =
                new TransitionPlanningContext(
                        VERSION_ID,
                        TRANSITION_ID + 1,
                        60L,
                        70L,
                        REPERTOIRE_ITEM_ID);

        when(authorizationService.requireOwnedTransitionVersion(
                EMAIL, CHOIR_ID, VERSION_ID))
                .thenReturn(Mono.empty());
        when(positionRepository.findPlanningContext(VERSION_ID))
                .thenReturn(Mono.just(otherTransition));

        StepVerifier.create(service.generate(
                        EMAIL,
                        CHOIR_ID,
                        CONCERT_ID,
                        TRANSITION_ID,
                        VERSION_ID))
                .expectErrorMatches(error ->
                        error instanceof ResponseStatusException response
                                && response.getStatusCode() == HttpStatus.NOT_FOUND)
                .verify();

        verify(authorizationService, never())
                .requireOwnedConcertWork(
                        EMAIL, CHOIR_ID, CONCERT_ID, REPERTOIRE_ITEM_ID);
        verify(generationService, never())
                .generate(TRANSITION_ID, VERSION_ID);
    }

    @Test
    void rejectsNonPositiveIdentifiersBeforeAuthorizing() {
        StepVerifier.create(service.generate(
                        EMAIL, CHOIR_ID, 0, TRANSITION_ID, VERSION_ID))
                .expectError(ResponseStatusException.class)
                .verify();

        StepVerifier.create(service.generate(
                        EMAIL, CHOIR_ID, CONCERT_ID, TRANSITION_ID, 0))
                .expectError(ResponseStatusException.class)
                .verify();

        verify(authorizationService, never())
                .requireOwnedTransitionVersion(
                        EMAIL, CHOIR_ID, VERSION_ID);
    }

    @Test
    void rejectsBlankEmailBeforeAuthorizing() {
        StepVerifier.create(service.generate(
                        " ", CHOIR_ID, CONCERT_ID, TRANSITION_ID, VERSION_ID))
                .expectError(ResponseStatusException.class)
                .verify();

        verify(authorizationService, never())
                .requireOwnedTransitionVersion(
                        " ", CHOIR_ID, VERSION_ID);
    }

    @Test
    void doesNotContinueWhenTransitionVersionAuthorizationFails() {
        RuntimeException authorizationError =
                new RuntimeException("Transition authorization failed");

        when(authorizationService.requireOwnedTransitionVersion(
                EMAIL, CHOIR_ID, VERSION_ID))
                .thenReturn(Mono.error(authorizationError));

        StepVerifier.create(service.generate(
                        EMAIL,
                        CHOIR_ID,
                        CONCERT_ID,
                        TRANSITION_ID,
                        VERSION_ID))
                .expectErrorMatches(error -> error == authorizationError)
                .verify();

        verify(positionRepository, never())
                .findPlanningContext(VERSION_ID);
        verify(generationService, never())
                .generate(TRANSITION_ID, VERSION_ID);
    }

    @Test
    void preferencesAreReadPerConcertAndNeverSharedBetweenConcerts() {
        TransitionAlternativeCandidate candidate = candidateForRanking();
        long otherConcertId = 21L;
        ConcertOptimizationPreferences first = new ConcertOptimizationPreferences(10, 20, 30, 40);
        ConcertOptimizationPreferences second = ConcertOptimizationPreferences.defaults();
        when(authorizationService.requireOwnedTransitionVersion(EMAIL, CHOIR_ID, VERSION_ID))
                .thenReturn(Mono.empty());
        when(positionRepository.findPlanningContext(VERSION_ID)).thenReturn(Mono.just(CONTEXT));
        when(authorizationService.requireOwnedConcertWork(EMAIL, CHOIR_ID, CONCERT_ID, REPERTOIRE_ITEM_ID))
                .thenReturn(Mono.empty());
        when(authorizationService.requireOwnedConcertWork(EMAIL, CHOIR_ID, otherConcertId, REPERTOIRE_ITEM_ID))
                .thenReturn(Mono.empty());
        when(preferencesService.get(EMAIL, CHOIR_ID, CONCERT_ID)).thenReturn(Mono.just(first));
        when(preferencesService.get(EMAIL, CHOIR_ID, otherConcertId)).thenReturn(Mono.just(second));
        when(generationService.generate(TRANSITION_ID, VERSION_ID))
                .thenReturn(Mono.just(List.of(candidate)));

        StepVerifier.create(service.generate(EMAIL, CHOIR_ID, CONCERT_ID, TRANSITION_ID, VERSION_ID))
                .assertNext(results -> assertThat(results.get(0).rankingExplanation().preferences())
                        .isEqualTo(first))
                .verifyComplete();
        StepVerifier.create(service.generate(EMAIL, CHOIR_ID, otherConcertId, TRANSITION_ID, VERSION_ID))
                .assertNext(results -> assertThat(results.get(0).rankingExplanation().preferences())
                        .isEqualTo(second))
                .verifyComplete();

        verify(preferencesService).get(EMAIL, CHOIR_ID, CONCERT_ID);
        verify(preferencesService).get(EMAIL, CHOIR_ID, otherConcertId);
    }

    private static TransitionAlternativeCandidate candidateForRanking() {
        TransitionAlternativeCandidate candidate = org.mockito.Mockito.mock(TransitionAlternativeCandidate.class);
        TransitionCoordinationAlternative alternative =
                org.mockito.Mockito.mock(TransitionCoordinationAlternative.class);
        org.mockito.Mockito.when(candidate.artisticAssessment()).thenReturn(
                new TransitionAlternativeArtisticAssessment(alternative, List.of(
                        notEvaluableFor(TransitionArtisticMetricCriterion.DISTANCE,
                                TransitionArtisticMetricNonEvaluabilityReason.COMMON_TO_ALL_ALTERNATIVES),
                        notEvaluableFor(TransitionArtisticMetricCriterion.CROSSINGS,
                                TransitionArtisticMetricNonEvaluabilityReason.REAL_TRAJECTORIES_NOT_DEFINED),
                        notEvaluableFor(TransitionArtisticMetricCriterion.COMPACTNESS,
                                TransitionArtisticMetricNonEvaluabilityReason.FUNCTIONAL_DEFINITION_MISSING),
                        notEvaluableFor(TransitionArtisticMetricCriterion.SECTION_CONTINUITY,
                                TransitionArtisticMetricNonEvaluabilityReason.SECTION_CONTINUITY_RULE_MISSING))));
        return candidate;
    }

    private static TransitionArtisticMetricAssessment notEvaluableFor(
            TransitionArtisticMetricCriterion criterion,
            TransitionArtisticMetricNonEvaluabilityReason reason) {
        return new TransitionArtisticMetricAssessment(
                criterion,
                TransitionArtisticMetricEvaluability.NOT_EVALUABLE,
                Optional.empty(),
                Optional.empty(),
                Optional.of(reason));
    }
}
