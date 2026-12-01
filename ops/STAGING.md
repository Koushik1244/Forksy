# Local staging

Local staging runs the production builds behind Caddy at https://localhost:8443. Only the HTTPS proxy and the Mailpit inbox listen on the host, both on loopback. PostgreSQL is on a private Docker network. Spring reads the database password from a Compose secret.

## Start the stack

From the repository root, create a local secret once. Reuse it when restarting the existing database.

```powershell
New-Item -ItemType Directory -Force .secrets | Out-Null
$secret = Join-Path (Resolve-Path .secrets).Path 'staging-db-password'
if (!(Test-Path -LiteralPath $secret)) {
    $bytes = New-Object byte[] 32
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    try { $random.GetBytes($bytes) } finally { $random.Dispose() }
    [IO.File]::WriteAllText($secret, [Convert]::ToBase64String($bytes))
}
docker compose --env-file .env.staging.example -f compose.staging.yaml up --build -d
```

The Compose secret file needs to be readable by the backend's container user (UID 10001) and the PostgreSQL container. The example uses a separate database and volume from the development stack. To override ports or the secret path, copy the example to .env.staging and pass that file to Compose.

## Check HTTPS and account email

Caddy creates a local root certificate. The following check trusts that certificate for this request only.

```powershell
docker compose --env-file .env.staging.example -f compose.staging.yaml cp proxy:/data/caddy/pki/authorities/local/root.crt .secrets/staging-ca.crt
$env:NODE_EXTRA_CA_CERTS = (Resolve-Path .secrets/staging-ca.crt).Path
node -e "fetch('https://localhost:8443/healthz').then(async response => { if (!response.ok) throw Error(response.status); console.log(await response.json()); })"
```

Expect the health status UP. The environment variable applies to Node processes launched from this PowerShell session. To check the browser, open https://localhost:8443 using a profile that trusts the local root. Register with a test address and open its verification message in the local inbox at http://localhost:8025. Mailpit captures verification and password reset links for testing.

## Review reports

Register and verify the staging account that should review reports. From the repository root, open PostgreSQL with:

```powershell
docker compose --env-file .env.staging.example -f compose.staging.yaml exec postgres psql -U forksy_staging -d forksy_staging
```

Set the moderator flag for the verified account. Replace the example address with that account's email.

```sql
UPDATE user_credentials
SET is_moderator = TRUE
WHERE email = 'moderator@example.test' AND email_verified_at IS NOT NULL;
```

Open **Moderation** in the account navigation. Moderators can dismiss a report or archive the conversation. Set the flag to FALSE to revoke access.

## Watch health and metrics

Start the monitoring profile from the repository root:

```powershell
docker compose --env-file .env.staging.example -f compose.staging.yaml --profile monitoring up --build -d
```

Open Prometheus at http://127.0.0.1:9090. Query **up{job="forksy"}** to check that the backend is being scraped. The **ForksyBackendUnavailable** alert appears under **Alerts** if scraping fails for one minute. Prometheus scrapes the backend on the Docker network. Caddy serves **/healthz** to the host and keeps the metrics endpoint off the HTTPS route.

Use **docker compose --env-file .env.staging.example -f compose.staging.yaml logs -f backend proxy** to inspect application and proxy logs. Backend staging logs use structured JSON. See [Backup and recovery](./RECOVERY.md) for image tagging, application rollback, and database restore.

## Stop the stack

```powershell
docker compose --env-file .env.staging.example -f compose.staging.yaml --profile monitoring down
```

This keeps the staging database and Caddy's local certificate in their named volumes.
