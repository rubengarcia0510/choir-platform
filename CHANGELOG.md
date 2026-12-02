# Changelog

All notable changes to this project are documented in this file.

## [0.5.0] - 2026-12-02

### Added

- Integrate concert artistic preferences into transition alternative assessment and ranking explanations.
- Expose artistic evaluability for distance, crossings, compactness, and section continuity.
- Explain structural ranking fallback when no comparable artistic metrics are available.
- Add an authenticated API endpoint to list choir transitions.

### Tests and validation

- Add coverage for artistic metric contracts, evaluability, preference integration, ranking explanations, and authorization.
- Add HTTP tests for transition listing, authentication, authorization, and empty results.


## [0.4.0] - 2026-11-29

### Added

- Reusable stage templates with boundaries, accesses, and elements.
- Immutable concert stage geometry snapshots.
- HTTP APIs for stage templates and concert stage geometry.
- SIMULTANEOUS and SEQUENTIAL coordination alternatives for director-defined movements.
- Deterministic structural ranking of transition alternatives.
- Conservative geometry assessment using NOT_EVALUABLE when available information is insufficient.

### Database

- Add migration V42 for reusable stage templates and immutable concert stage snapshots.
- Enforce choir ownership through composite foreign keys.
- Preserve source templates referenced by historical snapshots.

### Tests and validation

- Add domain, application, persistence, authorization, controller, and HTTP integration tests for stage templates and snapshots.
- Add tests for transition coordination generation, geometry evaluability, structural ranking, and the generation use case.
- Validate the complete H2 test suite.
- CI validates the production profile and Flyway migrations against PostgreSQL 16.

### Known limitations

- Transition alternatives organize movements already defined by the director; they do not calculate or modify movement routes.
- Structural ranking does not represent physical safety, speed, or artistic quality.
- Geometry assessment remains NOT_EVALUABLE when actual movement routes and sufficient geometric information are unavailable.
- Selecting, applying, and persisting a transition alternative is outside this release scope.

## [0.3.0] - 2026-11-25

### Added

- Formation position locks.
- Proximity constraints.
- Mobility constraints.
- Visibility constraints and application-level geometric evaluation.
- Constraint management APIs.
- Singer height snapshots.
- Composite movement validation.
- Structured validation errors with HTTP 409 responses.

### Database

- Add migrations V37–V41 for proximity constraints, singer height snapshots, physical constraints, mobility uniqueness, and mobility coordinate bounds.

### Tests and validation

- Add domain, application, persistence, controller, authorization, transaction rollback, and architecture tests for the constraint capabilities.
- Validate the release candidate with the H2 test suite and PostgreSQL 16 CI workflow.

### Known limitations

- Visibility evaluation is available through the application service, but is not yet exposed through a dedicated HTTP evaluation endpoint.
- Composite draft-movement validation currently includes position locks, proximity, and mobility; visibility evaluation is not yet part of that composite.
- Visibility evaluation is an approximation based on the available two-dimensional coordinates, depth, and singer height. It is not a full three-dimensional optical line-of-sight simulation.
