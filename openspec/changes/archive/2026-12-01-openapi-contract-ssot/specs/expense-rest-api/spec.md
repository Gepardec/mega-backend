# Spec Delta

## REMOVED Requirements

### Requirement: Expense REST API contract is defined spec-first
**Reason**: The rule applies to every bounded context and is now stated once in `rest-api-conventions` ("The OpenAPI contract is the single source of truth for the API surface"). The `Expense` tag is part of the contract itself.
**Migration**: None. The expense endpoints stay in the canonical OpenAPI contract under the `Expense` tag, and the REST adapter keeps implementing the generated interface.
