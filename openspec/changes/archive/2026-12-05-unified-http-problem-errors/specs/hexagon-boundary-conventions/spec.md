# Spec Delta

## ADDED Requirements

### Requirement: Hexagon failures carry a stable code and a transport-neutral category
A failure that hexagon domain or application code raises to reject a request SHALL carry a code from one shared catalogue and a category from a shared, transport-neutral vocabulary: not found, forbidden, conflict, unprocessable or invalid. Both SHALL be fixed per reason, not per throw site; topics raising the same reason SHALL share its code. Domain and application code SHALL NOT choose status codes; one shared inbound translation SHALL map categories to HTTP statuses.

#### Scenario: New domain failure declares its code and category
- **WHEN** a hexagon topic introduces a failure for a reason not yet in the catalogue
- **THEN** the catalogue gains one code for that reason with one of the shared categories, without referring to HTTP

#### Scenario: Inbound adapter translates the category
- **WHEN** a hexagon failure with category "not found" reaches the HTTP boundary
- **THEN** the API responds with `404` and the failure's code, without topic-specific mapping code

#### Scenario: Shared authorization failure uses the shared category
- **WHEN** the shared authenticated-actor or role check rejects a request
- **THEN** the failure has the "forbidden" category and the API responds with `403` and `code: "FORBIDDEN"`

### Requirement: Broken invariants are not classified as caller errors
A failure caused by inconsistent stored data or a broken invariant, which no different request could have avoided, SHALL NOT carry an error code or category. It SHALL surface as an unexpected server error.

#### Scenario: Data inconsistency is not reported as a caller error
- **WHEN** resolving the authenticated actor finds more than one user with the same email
- **THEN** the failure surfaces as an unexpected server error, not as "forbidden"
