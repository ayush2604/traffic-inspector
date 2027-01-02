# Traffic Inspector

An API rate limiting service. Your backend asks it whether a user may make one more request, and it replies yes or no, how many requests are left, and how long to wait.

It is a learning project, still in progress.

## Run it

You need Java 17, Docker and Maven.

```
git clone https://github.com/ayush2604/traffic-inspector.git
cd traffic-inspector
cp .env.example .env
docker compose up -d
mvn spring-boot:run
```
Change the password in .env before the first docker compose up -d, because the database keeps the first one it gets.
It starts on http://localhost:8080.

## Sign up

`POST /v1/customers`

```json
{ "name": "Asha", "email": "asha@example.com", "password": "my-secret-1" }
```

| Field | Rules |
|---|---|
| `name` | Required |
| `email` | Required, a valid address. Stored in lowercase |
| `password` | Required, 8 to 72 characters. Only a BCrypt hash is stored |

**Created (201)**

```json
{ "id": 1, "name": "Asha", "email": "asha@example.com", "createdAt": "2027-01-02T12:54:43.651385Z" }
```

**Email already taken (409)**

```json
{ "title": "Conflict", "status": 409, "detail": "This email is already in use." }
```

Missing or invalid fields give a 400, in the format shown under "Check a request".

## Log in

`POST /v1/login`

```json
{ "email": "asha@example.com", "password": "my-secret-1" }
```

**Logged in (200)**

```json
{ "token": "srDmZ-2fivD25tswrUhHLNJGLa9iT9_fX6gKKoGbsCE", "expiresAt": "2027-01-03T16:45:10.123456Z" }
```

The token is valid for 24 hours and is shown only once. Only its hash is stored.

**Wrong email or password (401)**

```json
{ "title": "Unauthorized", "status": 401, "detail": "Email or password is wrong." }
```

The reply is the same in both cases, so it doesn't show which emails are registered.

Missing or invalid fields give a 400, in the format shown under "Check a request".

## API keys

These three need the token from "Log in", sent as a header:

```
Authorization: Bearer srDmZ-2fivD25tswrUhHLNJGLa9iT9_fX6gKKoGbsCE
```

Without a valid token, all three give a 401.

| Address | Does |
|---|---|
| `POST /v1/api-keys` | Creates a key |
| `GET /v1/api-keys` | Lists your keys, cancelled ones too |
| `DELETE /v1/api-keys/{id}` | Cancels a key |

**Create**

```json
{ "label": "live server" }
```

`label` is required. It helps you tell your keys apart later.

**Created (201)**

```json
{ "id": 1, "label": "live server", "key": "rjAKgKI49-nxvrTY9Kftu9500PTqwOas4wzDNe9LsOg", "createdAt": "2027-01-02T18:28:16.233080Z" }
```

The key is shown only this once, because only its hash is stored. If you lose it, cancel it and create a new one.

**List (200)**

```json
[{ "id": 1, "label": "live server", "createdAt": "2027-01-02T18:28:16.233080Z", "revokedAt": null }]
```

`revokedAt` is `null` while the key is active.

**Cancel** gives a 204 with no content. It gives a 404 if you have no active key with this id, also when the key belongs to someone else.

## Check a request

`POST /v1/check`

```json
{ "rule": "login", "userId": "AAAAA" }
```

| Field | Meaning |
|---|---|
| `rule` | The name of the limit to apply. Required, but not used yet |
| `userId` | The user to count this request for. Required |

**Allowed (200)**

```json
{ "allowed": true, "remaining": 4, "retryAfterSeconds": null }
```

**Blocked (200)**

```json
{ "allowed": false, "remaining": 0, "retryAfterSeconds": 54 }
```

`retryAfterSeconds` is in whole seconds, rounded up, so that nobody retries too early.

A blocked user still gets status 200, because the check itself worked. Your backend decides what to tell the user, usually 429.

**Bad request (400)**

```json
{
  "title": "Bad Request",
  "status": 400,
  "detail": "Some fields are missing or empty.",
  "fields": { "userId": "must not be blank" }
}
```

## Run the tests

Docker must be running, but your own database and .env are not needed.

```
mvn clean test
```

GitHub Actions runs them on every pull request, and again after each merge to `main`.

## Known limits

- Every user gets 5 requests per minute. This can't be changed without editing the code.
- `rule` is ignored, so all rule names share the same count.
- Counts are kept in memory. They are lost on a restart, and two copies of the service would count separately.
- Memory use grows with every new user, because old users are never removed.
- The 409 at sign up shows that an email is registered.
- A password of up to 72 characters can still be too long for BCrypt, which allows 72 bytes. Letters such as `é` take more than one byte, and the request then fails with a 500.
- API keys can be created and cancelled, but `/v1/check` doesn't ask for one yet and works without an account.
- There is no logout, and expired tokens are never deleted.
- Nothing limits login attempts, so someone can keep guessing passwords.
- A login with an unknown email is answered faster than one with a wrong password, because no password is checked. Measuring that could show which emails are registered.
