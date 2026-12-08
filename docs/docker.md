# Running SRMS with Docker

Docker runs the whole app on any machine without an IDE, Java, Node or MySQL installed. Only
[Docker Desktop](https://www.docker.com/products/docker-desktop/) is needed.

```
docker-compose.yml
 ├── mysql    MySQL 8.4            data in volume "mysql-data"
 ├── app      screens + backend    on http://localhost:${APP_PORT}, documents in volume "documents"
 └── tunnel   (optional) Cloudflare quick tunnel for a public https link
```

The React screens are built into the backend, so the app is a single program on one port.

## First start

1. Install Docker Desktop and start it.
2. Copy this project folder to the machine.
3. Create the settings file and fill in real values:
   ```bash
   cp .env.example .env
   ```
   - `DB_PASSWORD` and `MYSQL_ROOT_PASSWORD`: long random passwords. They are set when the database is
     first created; changing them later does not change the existing database's passwords.
     **Do not edit them after the first start**: the app would log in with the new password, MySQL would refuse
     it ("Access denied for user 'srms'") and the app would keep restarting. To change `DB_PASSWORD` safely, run
     this right after saving the new value in `.env`:
     ```bash
     docker compose up -d mysql
     docker compose exec mysql sh -c 'mysql -uroot -p"$MYSQL_ROOT_PASSWORD" -e "ALTER USER \"$MYSQL_USER\"@\"%\" IDENTIFIED BY \"$MYSQL_PASSWORD\""'
     docker compose restart app
     ```
   - `SHOWROOM_*`: printed on invoices. The state code is the GST state code (Madhya Pradesh = 23).
   - `APP_PORT`: 8080, or another port if 8080 is busy.
4. Build and start:
   ```bash
   docker compose up -d --build
   ```
   The first build takes a few minutes. Then open `http://localhost:8080` (or your `APP_PORT`).
   Other devices on the same Wi-Fi: `http://<this machine's IP>:8080`.

The containers restart automatically if they stop and when Docker Desktop starts (enable
"Start Docker Desktop when you sign in" in Docker Desktop's settings so it survives a reboot).

## Everyday commands

| What | Command |
|---|---|
| Start | `docker compose up -d` |
| Stop (data is kept) | `docker compose down` |
| Status | `docker compose ps` |
| App logs | `docker compose logs -f app` |
| Update after new code | `docker compose up -d --build` |
| Back up database + documents | `scripts/backup.sh` → `backups/srms-<date>.tar.gz` |
| Restore a backup | `scripts/restore.sh backups/srms-<date>.tar.gz` |

Keep copies of the `backups/` files somewhere other than this machine.

**Never run `docker compose down -v`**: `-v` deletes the volumes, i.e. the database and all documents.

## Bring over data from the development setup

On the development Mac (with its local MySQL running), once:

```bash
scripts/import-local-data.sh
```

It exports the local `srms` database and `data/customer-documents`, packs them into
`backups/local-import-<date>.tar.gz` and restores that into Docker (asks before replacing).
To move data to another machine, copy that `.tar.gz` there and run `scripts/restore.sh <file>`.

## Run on another machine by pulling the image (push / pull)

The image is published once to Docker Hub (keep the repository **private**); other machines download it instead of
building from the source. The image holds only the app: never the database, documents or `.env` passwords.

### Releasing a new version (GitHub Actions, the usual way)

GitHub builds and publishes the image; nothing needs Docker on the Mac.

- **Every push** to any branch runs `.github/workflows/ci.yml`: backend tests, frontend lint and build.
  The result shows as ✅ / ❌ next to the commit and on pull requests.
- **A version tag** runs `.github/workflows/release.yml`: the same checks, then it builds for Intel/AMD and ARM
  and pushes `sachet16/mahadev-srms:<version>` and `:latest` to Docker Hub.

To release:

1. Merge the work into `main` (pull request, wait for ✅).
2. Tag `main` with the next version, never reusing one:
   ```bash
   git checkout main && git pull && git tag v1.3.1 && git push origin v1.3.1
   ```
3. Watch the run in the repository's **Actions** tab (about 6-10 minutes). Its summary shows the deploy command.
4. On the server: set `APP_IMAGE` in `.env` to the new version, then `docker compose pull && docker compose up -d --no-build`.

One-time setup (already done): repository secrets `DOCKERHUB_USERNAME` and `DOCKERHUB_TOKEN`
(Settings → Secrets and variables → Actions). The token is a Docker Hub personal access token with Read & Write;
when it expires, generate a new one and update `DOCKERHUB_TOKEN`. If a release fails, open the red step in the
Actions tab; nothing is published from a failed run.

### Publishing by hand (backup)

**On the development Mac, for each new version**

1. Once: create a Docker Hub account and a private repository named `mahadev-srms`, then `docker login`.
2. Publish (builds for Intel/AMD PCs and Apple Macs; needs a few GB of free disk the first time):
   ```bash
   scripts/publish.sh <dockerhub-user>/mahadev-srms 1.0.0
   ```
3. Make the package for the other machine (no source code inside):
   ```bash
   scripts/make-deploy-package.sh <dockerhub-user>/mahadev-srms 1.0.0
   ```
   Send `srms-deploy-1.0.0.zip`, plus a backup file (`scripts/backup.sh`) if it should get your data.

**On the other machine (first time)**

1. Docker Desktop running; on Windows use Git Bash for the commands.
2. Unzip `srms-deploy-1.0.0.zip`, open a terminal in the `srms` folder, then
   `cp .env.example .env` and set the two passwords (and `APP_PORT` if 8080 is busy).
3. Download and start:
   ```bash
   docker login
   docker compose pull
   docker compose up -d
   ```
4. Only to load data: put the backup in `backups/` and run `scripts/restore.sh backups/<file>.tar.gz`.
5. Open `http://localhost:8080`.

**Updating that machine to a new version**: change `APP_IMAGE` in its `.env` to the new version, then
`docker compose pull && docker compose up -d`. Its data stays in its volumes.

Each machine has its own separate database; data entered on one does not appear on the other.

## Public link (optional)

```bash
docker compose --profile tunnel up -d
docker compose logs tunnel | grep trycloudflare
```

This prints a temporary `https://<random>.trycloudflare.com` link reachable from anywhere. It changes every time
the tunnel restarts. The app has no login yet, so anyone with the link can see all data: share it only with
people you trust and stop it when not needed (`docker compose stop tunnel`).

## Where things live

| Data | Location |
|---|---|
| Database | Docker volume `srms_mysql-data` |
| Uploaded documents | Docker volume `srms_documents` (in the container: `/data/documents`) |
| Settings | `.env` (private, not in git) |
| Backups | `backups/` (not in git) |
