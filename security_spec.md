# Security Specification — Radiosali User Profile (`/users/{userId}`)

## 1. Data Invariants
1. A `/users/{userId}` document can only exist for the authenticated, email-verified user whose `request.auth.uid == userId`.
2. `uid` must equal both the path `{userId}` and `request.auth.uid`, and must match `^[a-zA-Z0-9_\-]+$` (length 1..128).
3. `email` must match `request.auth.token.email`, be valid format (`^[^\s@]+@[^\s@]+\.[^\s@]+$`), length 3..254, and cannot be spoofed to another user's email.
4. `isGmail` must be a boolean consistent with the verified email domain (`gmail.com` or `googlemail.com`).
5. `displayName` is a string bounded to 0..100 characters.
6. `photoUrl`, when present, is a string bounded to 0..500 characters and must be either empty or start with `https://`.
7. `createdAt` is immutable after creation and must equal `request.time` on creation.
8. `updatedAt` and `lastSignInAt` must equal `request.time` on both creation and update.
9. No shadow/extra fields (e.g., `role`, `isAdmin`, `subscriptionActive`, `isVerified`) are allowed.
10. Collection-wide `list` queries on `/users` are strictly denied (`allow list: if false`) to prevent PII enumeration.
11. Unauthenticated or non-owner `get`, `create`, `update`, and `delete` requests are strictly denied.

## 2. Dirty Dozen Attack Payloads (Must All Return `PERMISSION_DENIED`)
1. **Unauthenticated read**: `GET /users/uid_alice` with `auth = null`.
2. **Cross-user PII read**: `GET /users/uid_bob` with `auth.uid = uid_alice`.
3. **Collection list enumeration**: `LIST /users` with `auth.uid = uid_alice`.
4. **Unverified email spoofing**: `CREATE /users/uid_alice` with `email_verified = false`.
5. **Identity spoofing (UID mismatch)**: `CREATE /users/uid_bob` with `auth.uid = uid_alice` and `uid = "uid_bob"`.
6. **Email spoofing**: `CREATE /users/uid_alice` with `email = "admin@gmail.com"` while `auth.token.email = "alice@gmail.com"`.
7. **Shadow privilege field on create**: `CREATE /users/uid_alice` adding `isAdmin: true`.
8. **Shadow field on update**: `UPDATE /users/uid_alice` adding `isAdFree: true`.
9. **ID poisoning**: `CREATE /users/bad$id!with*invalid` with 200+ characters.
10. **Value poisoning (oversized displayName)**: `UPDATE /users/uid_alice` with `displayName` of 500 characters.
11. **Non-HTTPS photoUrl injection**: `UPDATE /users/uid_alice` with `photoUrl: "javascript:alert(1)"`.
12. **Client-forged timestamp / mutating `createdAt`**: `UPDATE /users/uid_alice` modifying `createdAt` or setting `updatedAt` to a client timestamp != `request.time`.
