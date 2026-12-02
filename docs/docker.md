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
