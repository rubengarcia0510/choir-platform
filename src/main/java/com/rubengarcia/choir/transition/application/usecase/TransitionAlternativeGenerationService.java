package com.rubengarcia.choir.transition.application.usecase;

import com.rubengarcia.choir.transition.application.model.TransitionAlternativeCandidate;
import java.util.List;
import reactor.core.publisher.Mono;

public interface TransitionAlternativeGenerationService {

    Mono<List<TransitionAlternativeCandidate>> generate(
            long transitionId,
            long transitionVersionId);
}
