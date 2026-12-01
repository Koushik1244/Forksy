# Backup and recovery

Run these commands from the repository root with the staging stack running. If you renamed the Compose project or copied the example environment file, use the same project and environment file throughout.

## Back up PostgreSQL

Create a PostgreSQL custom-format archive. Keep backup files in restricted storage outside Git.

```powershell
$backupDir = Join-Path (Resolve-Path .).Path '.secrets'
New-Item -ItemType Directory -Force $backupDir | Out-Null
$backup = Join-Path $backupDir ("forksy-{0}.dump" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
docker compose --env-file .env.staging.example -f compose.staging.yaml exec -T postgres pg_dump -U forksy_staging -d forksy_staging -Fc -f /tmp/forksy-backup.dump
docker compose --env-file .env.staging.example -f compose.staging.yaml cp postgres:/tmp/forksy-backup.dump $backup
```

## Rehearse a restore

Restore into a fresh database so the running staging database stays available. Choose a new database name for each rehearsal.

```powershell
$restoreDb = 'forksy_staging_restore_check'
docker compose --env-file .env.staging.example -f compose.staging.yaml cp $backup postgres:/tmp/forksy-restore.dump
docker compose --env-file .env.staging.example -f compose.staging.yaml exec -T postgres createdb -U forksy_staging $restoreDb
docker compose --env-file .env.staging.example -f compose.staging.yaml exec -T postgres pg_restore --exit-on-error --no-owner -U forksy_staging -d $restoreDb /tmp/forksy-restore.dump
docker compose --env-file .env.staging.example -f compose.staging.yaml exec -T postgres psql -U forksy_staging -d $restoreDb -c 'SELECT (SELECT count(*) FROM conversations) AS conversations, (SELECT count(*) FROM messages) AS messages;'
```

Compare counts with the source database and spot-check a known transcript and its message order. For an actual recovery, point the backend at the verified restored database during a planned cutover.

## Roll back the application images

Tag every staging build with its commit and keep the previous working tag:

```powershell
$env:FORKSY_STAGING_TAG = git rev-parse --short HEAD
docker compose --env-file .env.staging.example -f compose.staging.yaml --profile monitoring up --build -d
```

To roll back, replace **previous-release-tag** with the retained image tag:

```powershell
$env:FORKSY_STAGING_TAG = 'previous-release-tag'
docker compose --env-file .env.staging.example -f compose.staging.yaml up --no-build -d backend frontend
```

Verify HTTPS health and open Explore. Image rollback preserves the database volume and requires the previous application to support any migrations already applied. For an incompatible migration, rehearse recovery into a separate database before changing the live connection.
