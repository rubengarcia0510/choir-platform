package com.rubengarcia.choir.service;

import com.rubengarcia.choir.domain.Transition;
import com.rubengarcia.choir.repository.TransitionRepository;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

@Service
public class TransitionQueryServiceImpl implements TransitionQueryService {

    private final TransitionRepository transitionRepository;
    private final ResourceAuthorizationService authorizationService;

    public TransitionQueryServiceImpl(
            TransitionRepository transitionRepository,
            ResourceAuthorizationService authorizationService) {
        this.transitionRepository = transitionRepository;
        this.authorizationService = authorizationService;
    }

    @Override
    public Flux<Transition> list(String email, long choirId) {
        return authorizationService.requireOwnedChoir(email, choirId)
                .thenMany(transitionRepository.findByChoirIdOrderByIdAsc(choirId));
    }
}
