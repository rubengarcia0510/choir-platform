package com.rubengarcia.choir.api;

import com.rubengarcia.choir.service.TransitionQueryService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

@RestController
@RequestMapping("/api/choirs/{choirId}/transitions")
public class TransitionController {

    private final TransitionQueryService service;

    public TransitionController(TransitionQueryService service) {
        this.service = service;
    }

    @GetMapping
    public Flux<TransitionSummary> list(
            @PathVariable long choirId,
            Authentication authentication) {
        return service.list(authentication.getName(), choirId)
                .map(transition -> new TransitionSummary(
                        transition.getId(),
                        transition.getName(),
                        transition.getDescription()));
    }

    public record TransitionSummary(
            Long id,
            String name,
            String description) {
    }
}
