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
}
