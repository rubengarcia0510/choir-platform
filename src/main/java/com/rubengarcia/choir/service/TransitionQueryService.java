package com.rubengarcia.choir.service;

import com.rubengarcia.choir.domain.Transition;
import reactor.core.publisher.Flux;

public interface TransitionQueryService {

    Flux<Transition> list(String email, long choirId);
}
