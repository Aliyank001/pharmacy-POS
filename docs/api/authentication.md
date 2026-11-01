> Current default: portfolio-demo uses a fixed public login and temporary session storage. These persistent-mode notes apply only when the database profile is explicitly selected. See ../operations/portfolio-demo.md for current demo behavior.

# Admin signup, login and logout

This is a single-pharmacy, single-admin application. The first signup creates the admin; subsequent signups return 409 even after logout or backend restart. The account and first-admin uniqueness are stored in PostgreSQL. Restarting Java ends sessions but does not delete accounts or reopen signup. See ../database/persistence.md.

## Endpoints

| Method | Route | Purpose |
|---|---|---|
| GET | /api/auth/setup | Public setupRequired boolean |
| GET | /api/auth/csrf | Public CSRF token and headerName; establishes a session cookie |
| POST | /api/auth/signup | Create first admin and start a session (201) |
| POST | /api/auth/login | Authenticate existing admin and start a session (200) |
| GET | /api/auth/me | Current admin, requires login |
| POST | /api/auth/logout | Invalidate session, clear cookie (204) |

Send the session cookie on all requests. Every state-changing request, including login/signup/logout, requires a current CSRF token obtained from /api/auth/csrf in the returned headerName (X-CSRF-TOKEN). The frontend handles this automatically. Login/signup rotate both session ID and CSRF token; fetch a fresh token afterward. Anonymous business API requests return 401. Missing or invalid CSRF tokens return 403. Authentication is required even with medicine-demo enabled.

Signup JSON fields: name, email, cnic, password, confirmPassword.

- Name: trimmed, 2-100 characters, starts with a Unicode letter; remaining characters may be letters, marks, spaces, apostrophes, dots or hyphens.
- Email: trimmed/lowercased, maximum 254 characters, a supported email format with a domain suffix.
- CNIC: exactly 13 ASCII digits or XXXXX-XXXXXXX-X, first digit nonzero, rejects the same digit repeated. This is local format validation only, not NADRA identity verification. No uploads or external identity lookup are performed.
- Password: 8-64 characters, uppercase A-Z, lowercase a-z, a digit, a symbol, no whitespace, maximum 72 UTF-8 bytes (BCrypt limit).
- Confirm password must match exactly. Passwords are never trimmed.

Login JSON: email, password. Invalid credentials use a generic 401 message.

Responses include id, name, normalized email, maskedCnic and role ADMIN. Passwords are BCrypt-hashed (cost 12). Full CNIC is discarded after validation; only a SHA-256 fingerprint and masked display value are stored in PostgreSQL. Neither fingerprint nor password hash is returned. CNIC format validity does not prove a person's identity; use synthetic details in the portfolio demo.

Sessions use HttpOnly, SameSite=Lax cookies and expire after 30 minutes of inactivity. Enable SESSION_COOKIE_SECURE=true under HTTPS when deployment is implemented. Access controls cover medicines, stock, sales and demo seeding. The demo profile only provides local binding/port and sample-data availability; it no longer bypasses security.

Password recovery, email verification, login throttling and HTTPS deployment remain future work. Before exposing initial setup publicly, it also needs a controlled provisioning process so a stranger cannot claim the first admin account.

