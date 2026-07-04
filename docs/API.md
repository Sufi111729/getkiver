# GetKiver Provider Workflow API

## Manual Mobile Verification

Provider registration uses manual WhatsApp verification. The backend does not send WhatsApp or SMS messages.

- `POST /api/provider-verification/create-whatsapp-request`
  Body: `{ "phoneNumber": "9911008765" }`
  Returns a verification code, registration session id, expiry time, and `wa.me` click-to-chat URL.
- `POST /api/provider-verification/mark-message-sent`
  Body: `{ "requestId": 1 }`
  Marks the request as `MESSAGE_SENT`; this is not verification.
- `GET /api/provider-verification/status/{requestId}`
  Returns `PENDING`, `MESSAGE_SENT`, `VERIFIED`, `REJECTED`, or `EXPIRED`.

Only admin approval sets `mobileVerified=true` on the provider registration session. The business details form must submit `providerRegistrationSessionId` and the matching verified `primaryPhone`.

## Auth

- `POST /api/provider-auth/send-otp`
  Body: `{ "phone": "+919911008765", "purpose": "REGISTER_PROVIDER|LOGIN_PROVIDER|CLAIM_LISTING|CHANGE_PHONE" }`
- `POST /api/provider-auth/verify-otp`
  Body: `{ "phone": "+919911008765", "otp": "123456", "purpose": "REGISTER_PROVIDER" }`
- `POST /api/provider-auth/login`
  Body: `{ "phone": "+919911008765", "otp": "123456" }`
  Returns: `{ "token": "...", "userId": 1, "role": "TECHNICIAN|ADMIN", "phone": "+919911008765" }`

Development OTPs are logged only when `OTP_DEV_LOG=true`. OTP hashes are stored with BCrypt and expire according to `OTP_EXPIRATION_MINUTES`.

## Public Provider APIs

- `GET /api/providers/search`
  Existing OSM search. Results auto-save valid imported providers and return public cards with one `primaryPhone`, verification flags, availability, WhatsApp, and claim eligibility.
- `GET /api/providers/{providerId}`
- `GET /api/providers/search-existing?query=malik`
- `POST /api/providers/register`
  Creates a `PENDING` registration request after `REGISTER_PROVIDER` OTP verification.
- `POST /api/providers/{providerId}/claim`
  Creates a `PENDING` claim request after `CLAIM_LISTING` OTP verification.

## Technician APIs

Use `Authorization: Bearer <token>` with a `TECHNICIAN` JWT.

- `GET /api/provider/me`
- `GET /api/provider/me/profile`
- `POST /api/provider/me/update-request`
- `PUT /api/provider/me/availability`
- `POST /api/provider/me/work-photos`
- `DELETE /api/provider/me/work-photos/{photoId}`
- `GET /api/provider/me/requests`

Availability updates are immediate. Public profile fields such as business name, phone, address, service category, location, and service details require admin approval through update requests.

## Admin APIs

Use `Authorization: Bearer <token>` with an `ADMIN` JWT. Set `ADMIN_PHONE` and login with OTP to bootstrap an admin account.

- `GET /api/admin/providers?query=...`
- `GET /api/admin/provider-registrations`
- `GET /api/admin/provider-claims`
- `GET /api/admin/provider-update-requests`
- `GET /api/admin/mobile-verifications`
- `PUT /api/admin/mobile-verifications/{requestId}/approve`
- `PUT /api/admin/mobile-verifications/{requestId}/reject`
- `PUT /api/admin/provider-registrations/{requestId}/approve`
- `PUT /api/admin/provider-registrations/{requestId}/reject`
- `PUT /api/admin/provider-claims/{claimId}/approve`
- `PUT /api/admin/provider-claims/{claimId}/reject`
- `PUT /api/admin/provider-update-requests/{requestId}/approve`
- `PUT /api/admin/provider-update-requests/{requestId}/reject`
- `PUT /api/admin/providers/{providerId}/suspend`
- `PUT /api/admin/providers/{providerId}/activate`

Admin actions write `provider_audit_logs` entries with admin id, action type, old/new snapshots, notes, and timestamp.

## Frontend Routes

- `/` customer search
- `/partner` registration entry and new business form
- `/claim-listing` existing listing claim flow
- `/provider-login` OTP login
- `/provider-dashboard` technician dashboard
- `/admin/provider-verifications`
- `/admin/mobile-verifications`
- `/admin/provider-claims`
- `/admin/provider-update-requests`
- `/admin/providers`
