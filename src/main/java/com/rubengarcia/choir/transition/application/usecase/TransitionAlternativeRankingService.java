package com.rubengarcia.choir.transition.application.usecase;

import com.rubengarcia.choir.service.ResourceAuthorizationService;
import com.rubengarcia.choir.transition.application.model.TransitionAlternativeCandidate;
import com.rubengarcia.choir.transition.application.model.TransitionAlternativeRankingResult;
import com.rubengarcia.choir.transition.application.port.out.TransitionPlanningPositionRepository;
import com.rubengarcia.choir.transition.domain.ConcertOptimizationPreferences;
import com.rubengarcia.choir.transition.domain.TransitionPlanningContext;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Service
public class TransitionAlternativeRankingService {

    private final ResourceAuthorizationService authorizationService;
    private final TransitionPlanningPositionRepository positionRepository;
    private final ConcertOptimizationPreferencesService preferencesService;
    private final TransitionAlternativeGenerationService generationService;

    public TransitionAlternativeRankingService(
            ResourceAuthorizationService authorizationService,
            TransitionPlanningPositionRepository positionRepository,
            ConcertOptimizationPreferencesService preferencesService,
            TransitionAlternativeGenerationService generationService) {
        this.authorizationService = Objects.requireNonNull(
                authorizationService, "authorizationService");
        this.positionRepository = Objects.requireNonNull(
                positionRepository, "positionRepository");
        this.preferencesService = Objects.requireNonNull(
                preferencesService, "preferencesService");
        this.generationService = Objects.requireNonNull(
                generationService, "generationService");
    }

    public Mono<List<TransitionAlternativeRankingResult>> generate(
            String email,
            long choirId,
            long concertId,
            long transitionId,
            long transitionVersionId) {

        if (email == null || email.isBlank()
                || choirId <= 0
                || concertId <= 0
                || transitionId <= 0
                || transitionVersionId <= 0) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El usuario y todos los identificadores son obligatorios"));
        }

        return authorizationService.requireOwnedTransitionVersion(
                        email, choirId, transitionVersionId)
                .then(Mono.defer(() -> positionRepository.findPlanningContext(transitionVersionId)))
                .filter(context -> isValidContext(
                        context, transitionId, transitionVersionId))
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La versión no pertenece a la transición o no tiene snapshots válidos")))
                .flatMap(context -> authorizeConcertWork(
                        email, choirId, concertId, context))
                .flatMap(preferences -> generateWithPreferences(
                        transitionId, transitionVersionId, preferences));
    }

    private Mono<ConcertOptimizationPreferences> authorizeConcertWork(
            String email,
            long choirId,
            long concertId,
            TransitionPlanningContext context) {

        return authorizationService.requireOwnedConcertWork(
                        email,
                        choirId,
                        concertId,
                        context.repertoireItemId())
                .then(Mono.defer(() -> preferencesService.get(email, choirId, concertId)));
    }

    private Mono<List<TransitionAlternativeRankingResult>> generateWithPreferences(
            long transitionId,
            long transitionVersionId,
            ConcertOptimizationPreferences preferences) {

        return generationService.generate(transitionId, transitionVersionId)
                .map(candidates -> candidates.stream()
                        .map(candidate ->
                                TransitionAlternativeRankingResult.structuralFallback(
                                        candidate, preferences))
                        .toList());
    }

    private boolean isValidContext(
            TransitionPlanningContext context,
            long transitionId,
            long transitionVersionId) {

        return context.transitionId() == transitionId
                && context.transitionVersionId() == transitionVersionId
                && context.repertoireItemId() > 0
                && context.fromFormationVersionId() > 0
                && context.toFormationVersionId() > 0
                && context.fromFormationVersionId()
                        != context.toFormationVersionId();
    }
}
