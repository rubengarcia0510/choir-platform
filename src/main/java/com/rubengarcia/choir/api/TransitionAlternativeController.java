package com.rubengarcia.choir.api;

import com.rubengarcia.choir.transition.application.model.TransitionAlternativeRankingResult;
import com.rubengarcia.choir.transition.application.usecase.TransitionAlternativeRankingService;
import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/choirs/{choirId}/transitions/{transitionId}/versions/{transitionVersionId}/alternatives")
public class TransitionAlternativeController {

    private final TransitionAlternativeRankingService service;

    public TransitionAlternativeController(
            TransitionAlternativeRankingService service) {
        this.service = service;
    }

    @GetMapping
    @ResponseStatus(HttpStatus.OK)
    public Mono<List<TransitionAlternativeRankingResult>> generate(
            @PathVariable @Positive long choirId,
            @PathVariable @Positive long transitionId,
            @PathVariable @Positive long transitionVersionId,
            @RequestParam @Positive long concertId,
            Authentication authentication) {

        return service.generate(
                authentication.getName(),
                choirId,
                concertId,
                transitionId,
                transitionVersionId);
    }
}
