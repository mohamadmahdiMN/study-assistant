# Deploy Study Assistant on one VM

This setup targets a small class or personal demo. It uses Caddy for public HTTPS, Node for the React build, Socket.IO and the API proxy, and Java 21 for Spring Boot. The `localserver` profile stores H2 and uploaded files in one Docker volume. It starts with an empty database. Existing MySQL or in-memory data is separate. Run one API instance and one web instance. Live rooms are temporary and end on restart or after one hour.

## Staying within free allowances

One option is an eligible [Oracle Always Free VM](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) in your home region. An Ampere A1 with 1 OCPU and 6 GB RAM is a reasonable starting size. Confirm free eligibility, availability, volume and traffic allowances before provisioning. Idle instances can be reclaimed. Keep independent backups. No hosting or quota is guaranteed.

Use a hostname you control, including a free subdomain if available. The [Groq free plan](https://console.groq.com/docs/rate-limits) has request and token limits. The email features require an SMTP service with a verified sender and STARTTLS. Check its free tier and whether your host allows outbound TCP 587. No paid database, object store or Redis is required.

## Install

1. Use a Linux VM with Docker Engine and the Docker Compose plugin. Point the hostname at the VM. Allow inbound TCP 80 and 443 in the cloud firewall and on the server. Keep database and internal app ports private.
2. Copy the project source to the VM, or clone a revision that includes `compose.yaml`. Work in the repository root.
3. Create a private environment file once. The two generated secrets must remain stable across upgrades.

```sh
umask 077
test ! -e .env && sed \
  -e "s/^DB_PASSWORD=$/DB_PASSWORD=$(openssl rand -hex 32)/" \
  -e "s/^JWT_SECRET=$/JWT_SECRET=$(openssl rand -hex 64)/" \
  .env.example > .env
```

4. Edit the root `.env`. Set `DOMAIN` to a hostname without a scheme, port or path. Enter `GROQ_API_KEY`, `MAIL_FROM`, `SMTP_HOST`, `SMTP_USERNAME` and `SMTP_PASSWORD`. Quote values with single quotes if they contain dollar signs. The local `backend/.env` is separate. Never put secrets into frontend variables, a Git commit or a Docker image.
5. Validate and start the services.

```sh
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose logs --tail 60 api web https
```

6. Wait for the Spring startup message and certificate issuance. Visit the HTTPS site, register, sign in and request verification under account settings. Check the email link and password recovery with a test address you control. Create a set with two different answers, then join Live Quiz from another account. Check a file download after `docker compose restart api`.

## Operations and boundaries

- To upgrade, back up first, replace the source, then run `docker compose up --build -d`. Preserve the same Compose project name and secrets. Never use `docker compose down -v` unless intentionally erasing the database.
- For a consistent backup, stop writes and copy the data while the API is stopped.

```sh
umask 077
mkdir -p backups
docker compose stop api
docker compose cp api:/data/studyassistant.mv.db "backups/study-$(date +%Y%m%d-%H%M%S).mv.db"
docker compose start api
```

  Keep an encrypted copy off the VM along with the secrets. Test restoring to a separate volume with the same H2 version and database credentials before relying on backups.
- AI features send the requested content to Groq. Web research sends the search query to Crossref and uses publication metadata and available abstracts. Verify the cited work before relying on the synthesis. Uploads support text, selectable PDFs, images and audio. Word documents are stored for download only. Batch problems should use one question per line or numbered items. Graphing supports simple explicit functions of x.
- The exam leaderboard displays names and results to signed-in users. One-click demo login is enabled locally in development. For the combined cloud image, set the build argument `VITE_DEMO_LOGIN=true` to enable it. Each browser stores its own random demo credentials. Use only sample data on shared devices. Registration is open and email confirmation is optional. For a private class, restrict access at the reverse proxy or network before launch. Set usage limits before inviting an unrestricted public audience. Watch disk use and provider quotas.
- Google and Apple sign-in, subscriptions, Knowledge Base and website or YouTube extraction are outside this deployment's supported features. Some existing controls for those features may still appear.
