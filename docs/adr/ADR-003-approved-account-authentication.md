# ADR-003: Approved accounts with HTTP Basic, BCrypt and backend role checks

**Status:** Accepted (implemented in Milestone 4)

## Context
Only real SDU club members may use the platform, and only Club Heads may change their club's meetings.
Our original requirement says accounts are approved manually: users cannot register themselves or choose their own role or club.
We need simple authentication for a local preview, without connecting to the university login system or sending emails.

## Decision
- Accounts already exist in PostgreSQL (`AppUser`): email, BCrypt password hash, role and club.
- Three roles: `CLUB_HEAD`, `MEMBER`, `ROOM_COORDINATOR`.
- Users sign in with email and password using **HTTP Basic** (Spring Security). The session is stateless.
- The **backend** checks the role for each request in `SecurityConfig`:
  - `GET /api/meetings` – Club Head or Member
  - creating meetings – Club Head only
  - any other request – denied by default
- Demo accounts are created by `DemoAccounts` only when `DEMO_ACCOUNTS_ENABLED=true`. Their passwords come from environment variables.

## Reasons
- Matches the requirement of manually approved accounts: there is no registration endpoint.
- Hiding buttons in the frontend is not enough, so permissions are enforced in the backend.
- BCrypt means a copied database does not reveal real passwords.
- HTTP Basic is built into Spring Security and is enough for a local preview.

## Alternative considered
**JWT tokens with a login endpoint.** More flexible and the user stays logged in after a page refresh, but it needs token creation, expiry and refresh logic. Too much for the preview.

**University SSO login.** Best for real use, but we have no access to the university system.

## Consequences
**Positive**
- Simple, secure-by-default setup: unknown requests are denied.
- No passwords in the code or in Git.

**Negative**
- Credentials are kept in page memory, so refreshing the page requires signing in again.
- HTTP Basic sends credentials with every request, so a public deployment must use HTTPS.
- New accounts must be added to the database manually; there is no admin screen yet.
