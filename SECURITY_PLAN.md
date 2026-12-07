# HRMS Microservices Security Implementation Plan

## Current State

None of the five existing Maven modules currently include `spring-boot-starter-security` or an identity provider.
To avoid introducing an incompatible authentication scheme while still protecting sensitive administrative actions during development:

- HR/Admin operations (`POST /api/attendance/manual`, `DELETE /api/attendance/{id}`, `POST /api/payroll/{id}/recalculate`, `PATCH /api/salary-slips/{id}/payment-status`) enforce role verification via the `X-User-Role` header (`HR` or `ADMIN`), returning `403 Forbidden` when missing or unauthorized.
- These header checks are **not** a substitute for cryptographic authentication in production and must be backed by a trusted API Gateway / JWT layer before production deployment.

## Recommended Production Security Architecture

1. **Centralized Identity & JWT Issuance (OAuth2 / OIDC or Auth Service)**:
   - Use an OAuth2 Authorization Server (e.g., Keycloak or Spring Authorization Server) issuing signed RS256 JWTs containing `sub` (user ID), `employeeId`, and `roles` (`ROLE_ADMIN`, `ROLE_HR`, `ROLE_EMPLOYEE`).
2. **HRMS API Gateway (`hrmsApiGateway`)**:
   - Add `spring-boot-starter-oauth2-resource-server` / `spring-boot-starter-security` to validate JWT signatures at the edge.
   - Strip untrusted client `X-User-Role` / `X-Employee-Id` headers and inject verified claims downstream, or forward the signed `Authorization: Bearer <token>` header to all microservices.
   - Expose `/eureka/**` only on a private/admin network or protect Eureka Server with HTTP Basic + TLS.
3. **Downstream Resource Servers (`employee`, `attenadance`, `salary`)**:
   - Configure each microservice as a stateless OAuth2 Resource Server (`@EnableMethodSecurity`) verifying JWTs independently (defense in depth).
   - **Employee Service**: `ADMIN`/`HR` for create/update/delete/status; `EMPLOYEE` allowed read access only to their own `/api/employees/{id}` record (`@PreAuthorize("hasAnyRole('HR','ADMIN') or #id == authentication.principal.claims['employeeId']")`).
   - **Attendance Service**: `EMPLOYEE` allowed check-in/out and viewing own history; `HR`/`ADMIN` required for manual marking, updates, and deletions.
   - **Salary Service**: `HR`/`ADMIN` required for components, structures, assignments, payroll generation, recalculations, and payment status updates; `EMPLOYEE` allowed read/PDF download only for their own salary slips.
4. **Inter-Service Authentication**:
   - Forward service-to-service bearer tokens or use OAuth2 Client Credentials (`SCOPE_internal`) for `ATTENDANCE-SERVICE -> EMPLOYEE-SERVICE` and `SALARY-SERVICE -> EMPLOYEE-SERVICE / ATTENDANCE-SERVICE`.
5. **Transport & Secrets**:
   - Terminate TLS at the Gateway/Ingress, keep MySQL and Eureka credentials in secret managers or environment variables, and rotate secrets regularly.
