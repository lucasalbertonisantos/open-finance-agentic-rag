# Deploy to AWS Lightsail

One Linux server runs everything with Docker Compose: Caddy (HTTPS), the backend, PostgreSQL with
pgvector and a daily backup. Only ports 80 and 443 are open to the internet; the backend and the
database are reachable only inside Docker. The answers come from the Anthropic API and the emails
go through the Hostinger mailbox.

```
Internet ──443──▶ Caddy ──▶ backend (Spring Boot + embedding model) ──▶ PostgreSQL + pgvector
                                │                                          ▲
                                ├──▶ Anthropic API (answers)               │
                                └──▶ smtp.hostinger.com (emails)     backup (daily pg_dump)
```

Prices change; check them on each page before creating anything.

## 1. Before the server

- **Anthropic**: an API key in a workspace with a monthly spend limit.
- **Mailbox**: `noreply@` in the domain, with SPF, DKIM and DMARC records in its DNS.
- **Domain**: access to the DNS of `lucasalbertoni.dev` at Cloudflare.

## 2. AWS account

1. Create the account. The free plan lasts 6 months from this moment, so create it only when the
   rest is ready.
2. Turn on **MFA** for the root user (account menu > Security credentials).
3. **Billing > Budgets**: create a monthly cost budget (for example US$ 30) with email alerts at
   50% and 80%. The credits hide the cost, so the alert is what tells you something is wrong.

## 3. Lightsail instance

1. Lightsail > **Create instance**: Linux/Unix, **OS Only > Ubuntu 24.04 LTS**, the region closest
   to the users that is offered, and the plan with **4 GB of memory** (x86).
2. SSH key: create a new key pair and download it, or upload the public key of your machine.
3. After it starts, **Networking**:
   - Create a **static IP** and attach it to the instance.
   - Firewall (IPv4 and IPv6): keep **SSH 22** (restricted to your IP if it does not change
     often), add **HTTP 80** and **HTTPS 443**, remove anything else.

## 4. Prepare the server

Connect with `ssh -i <key> ubuntu@<static IP>`. Lightsail already accepts only keys, not passwords.

```sh
sudo apt update && sudo apt -y upgrade

# 2 GB of swap: building the image needs more memory than running it
sudo fallocate -l 2G /swapfile && sudo chmod 600 /swapfile
sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile none swap sw 0 0' | sudo tee -a /etc/fstab

# Docker, with the official install script
curl -fsSL https://get.docker.com | sudo sh
sudo usermod -aG docker ubuntu
exit   # connect again so the docker group applies
```

Ubuntu installs security updates by itself (`unattended-upgrades`); keep it on.

## 5. Get the code

The repository is private, so the server gets a **deploy key**: an SSH key that can only read this
repository.

```sh
ssh-keygen -t ed25519 -f ~/.ssh/github_deploy -N "" -C "lightsail deploy"
cat ~/.ssh/github_deploy.pub
```

On GitHub: repository > Settings > **Deploy keys** > Add key, paste the public key and leave
**Allow write access** unchecked. Then:

```sh
cat >> ~/.ssh/config <<'EOF'
Host github.com
  IdentityFile ~/.ssh/github_deploy
EOF
git clone git@github.com:<owner>/open-finance-agentic-rag.git
cd open-finance-agentic-rag
```

## 6. DNS

At Cloudflare, DNS > Records > Add record: type **A**, name **rag**, IPv4 the static IP, **Proxy
status: DNS only** (grey cloud). With the proxy on, the requests would come from Cloudflare and the
limits per IP would see its addresses instead of the users'.

Wait until `dig +short rag.lucasalbertoni.dev` answers the static IP: Caddy needs it to get the
certificate.

## 7. Settings

```sh
cp .env.example .env
chmod 600 .env
openssl rand -base64 32   # DB_PASSWORD
openssl rand -base64 48   # JWT_SECRET
nano .env
```

Fill every value. The secrets live only in this file, on this server.

## 8. Start

```sh
docker compose -f docker-compose.prod.yml up -d --build
docker compose -f docker-compose.prod.yml logs -f
```

The first build downloads the dependencies and takes several minutes. Then:

```sh
curl https://rag.lucasalbertoni.dev/actuator/health   # {"status":"UP",...}
```

## 9. First test

At `https://rag.lucasalbertoni.dev/swagger-ui.html`:

1. `POST /api/users` with the `ADMIN_EMAIL`. The code must arrive by email: check the spam folder
   too.
2. `POST /api/users/activation` with the code: store the password it returns.
3. `POST /api/auth/login`, then paste the `accessToken` in **Authorize**.
4. `POST /api/documents/RES_CONJ_1/ingest`. The first ingestion downloads the embedding model
   (449 MB) and takes a few minutes.
5. `POST /api/documents/RES_CONJ_1/approve`.
6. `POST /api/questions` with
   `{"question": "Qual o prazo de validade de um consentimento?", "model": "claude-haiku-5-5"}`.
7. In the Anthropic console, check that the usage shows the call.

Then ingest and approve the other documents, one at a time. The daily check updates them at 03:00
UTC.

## 10. Operation

- **Update**: `git pull && docker compose -f docker-compose.prod.yml up -d --build`.
- **Logs**: `docker compose -f docker-compose.prod.yml logs -f backend`.
- **Backups**: one file a day in `backups/`, the last 7 days. They stay on the same server; copy
  them out from time to time (`scp`) or turn on Lightsail automatic snapshots.
- **Restore** a backup into an empty database:
  `gunzip -c backups/openfinance-<date>.sql.gz | docker compose -f docker-compose.prod.yml exec -T db psql -U openfinance -d openfinance`.
- **Anthropic limit**: raise the workspace limit to about US$ 3 once everything works, so the
  service limit of 1500 questions acts before it.
- **Keys**: give the production API key an expiry and replace it before it ends; the same for the
  mailbox password if it leaks.

## Security checklist

- [ ] MFA on AWS, Cloudflare, Hostinger, Anthropic and GitHub.
- [ ] Budget alert on AWS and spend limit on Anthropic.
- [ ] Firewall with only 22, 80 and 443; SSH only with keys.
- [ ] `.env` with `chmod 600`, never committed.
- [ ] Deploy key without write access.
- [ ] DNS record with the Cloudflare proxy off (or Caddy configured to trust Cloudflare).
- [ ] DNSSEC on at Cloudflare.
