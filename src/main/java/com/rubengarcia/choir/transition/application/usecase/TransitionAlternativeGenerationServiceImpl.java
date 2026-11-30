package com.rubengarcia.choir.transition.application.usecase;

import com.rubengarcia.choir.transition.application.model.TransitionAlternativeCandidate;
import com.rubengarcia.choir.transition.application.port.out.TransitionMovementStepRepository;
import com.rubengarcia.choir.transition.application.port.out.TransitionPlanningPositionRepository;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeGeometryEvaluator;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeArtisticEvaluator;
import com.rubengarcia.choir.transition.domain.TransitionCoordinationAlternativeGenerator;
import com.rubengarcia.choir.transition.domain.TransitionAlternativeStructuralRanker;
import com.rubengarcia.choir.transition.domain.TransitionPlanningContext;
import com.rubengarcia.choir.transition.domain.TransitionTrajectoryAnalyzer;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Service
public class TransitionAlternativeGenerationServiceImpl
        implements TransitionAlternativeGenerationService {

    private final TransitionPlanningPositionRepository positionRepository;
    private final TransitionMovementStepRepository movementStepRepository;

    private final TransitionCoordinationAlternativeGenerator generator =
            new TransitionCoordinationAlternativeGenerator();

    private final TransitionTrajectoryAnalyzer trajectoryAnalyzer =
            new TransitionTrajectoryAnalyzer();

    private final TransitionAlternativeArtisticEvaluator artisticEvaluator =
            new TransitionAlternativeArtisticEvaluator();

    private final TransitionAlternativeGeometryEvaluator geometryEvaluator =
            new TransitionAlternativeGeometryEvaluator();

    private final TransitionAlternativeStructuralRanker structuralRanker =
            new TransitionAlternativeStructuralRanker();

    public TransitionAlternativeGenerationServiceImpl(
            TransitionPlanningPositionRepository positionRepository,
            TransitionMovementStepRepository movementStepRepository) {
        this.positionRepository = positionRepository;
        this.movementStepRepository = movementStepRepository;
    }

    @Override
    public Mono<List<TransitionAlternativeCandidate>> generate(
            long transitionId,
            long transitionVersionId) {

        if (transitionId <= 0 || transitionVersionId <= 0) {
            return Mono.error(new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Los identificadores de transición y versión deben ser positivos"));
        }

        return positionRepository.findPlanningContext(transitionVersionId)
                .filter(context -> isValidContext(
                        context, transitionId, transitionVersionId))
                .switchIfEmpty(Mono.error(new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "La versión no pertenece a la transición o no tiene snapshots válidos")))
                .flatMap(this::generateFromContext);
    }

    private Mono<List<TransitionAlternativeCandidate>> generateFromContext(
            TransitionPlanningContext context) {

        return Mono.zip(
                        positionRepository
                                .findByTransitionVersionId(
                                        context.transitionVersionId())
                                .collectList(),
                        movementStepRepository
                                .findByTransitionVersionId(
                                        context.transitionVersionId())
                                .collectList())
                .map(data -> {
                    var positions = data.getT1();
                    var movementSteps = data.getT2();

                    var trajectoryAnalysis = trajectoryAnalyzer.analyze(
                            context,
                            positions,
                            movementSteps);

                    var alternatives = structuralRanker.rank(
                            generator.generate(movementSteps));

                    List<TransitionAlternativeCandidate> candidates =
                            alternatives.stream()
                                    .map(alternative ->
                                            new TransitionAlternativeCandidate(
                                                    alternative,
                                                    geometryEvaluator.evaluate(
                                                            alternative,
                                                            trajectoryAnalysis),
                                                                                                artisticEvaluator.evaluate(alternative)))
                                    .toList();

                    return List.copyOf(candidates);
                });
    }

    private boolean isValidContext(
            TransitionPlanningContext context,
            long transitionId,
            long transitionVersionId) {

        return context.transitionId() == transitionId
                && context.transitionVersionId() == transitionVersionId
                && context.fromFormationVersionId() > 0
                && context.toFormationVersionId() > 0
                && context.fromFormationVersionId()
                        != context.toFormationVersionId();
    }
}
