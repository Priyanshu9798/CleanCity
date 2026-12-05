# Upstash Redis (free) on Render

CleanCity's OTP store uses Spring Data Redis + Lettuce and an atomic Lua verification script. **Use Upstash's native Redis TCP/TLS connection, not its HTTPS REST API.** No paid Redis plan or application-level HTTP rewrite is required.

## Render environment

Set these values on the **CleanCity** Render service, using the Upstash database's **Redis / TCP connection** details:

- `SPRING_PROFILES_ACTIVE=prod`
- `UPSTASH_REDIS_URL=rediss://default:<REDIS_TCP_PASSWORD>@<REDIS_TCP_ENDPOINT>:<REDIS_TCP_PORT>` (secret; paste the actual connection URI from Upstash)
- If the Upstash URL contains characters that need URI encoding, use the exact URI copied from the Upstash dashboard.
- Remove or correct the old `REDIS_PORT` value. It was configured as an `https://...upstash.io` URL and is **not** a port. The prod profile no longer reads this legacy variable, but leaving it is misleading.
- Do not use `UPSTASH_REDIS_REST_URL` or `UPSTASH_REDIS_REST_TOKEN` as TCP credentials.

For a split configuration instead of `UPSTASH_REDIS_URL`, set `UPSTASH_REDIS_HOST`, `UPSTASH_REDIS_PORT` (numeric), `UPSTASH_REDIS_USERNAME`, `UPSTASH_REDIS_PASSWORD` and `REDIS_SSL=true`. The single URI is preferred.

**Never commit the Redis URL/password.** The URL in Render is a secret and should not be placed in a `VITE_*` frontend variable.

## Verification

1. Save Render environment values and deploy the branch/merged commit.
2. Confirm the application starts; the previous `Cannot parse port number: https://...` error should disappear.
3. Test the actual collection OTP issue/verify flow using authorized test accounts. The health endpoint alone does not prove OTP Redis operations work.
4. Review Render logs for `RedisConnectionFailureException`, TLS, authentication errors, and exceptions during OTP operations.
5. To test without exposing secrets, use a local Redis client with the TLS URI and `PING`; expect `PONG`.

## Local development

The default `application.properties` continues to support local Redis with `REDIS_HOST`, `REDIS_PORT`, and other `REDIS_*` variables. The Upstash overrides apply only under `prod`.

## Important

A code commit cannot supply the actual Upstash TCP credential or endpoint. Configure the real values in Render. If a hosting firewall, connectivity, or provider setting blocks TCP, the new configuration cannot bypass that; inspect the actual error before changing the OTP design.
