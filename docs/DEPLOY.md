# Deploy MindEase for free (about 20 minutes)

Stack: **Render** free web service (runs the Docker image) + **TiDB Cloud Starter** free database (MySQL-compatible, 5 GiB, no credit card, does not expire). Render's own free database is deleted after 30 days, so it isn't used here.

Free-tier trade-offs: the app sleeps after 15 minutes without visitors and takes about a minute to wake up; 750 free hours a month. Fine for a demo and a small pilot; move to a paid plan (about $7/month) before a large rollout.

## 1. Database (TiDB Cloud)
1. Sign up at tidbcloud.com and create a **Starter** cluster. Pick the region closest to India (Mumbai or Singapore if offered).
2. Open the cluster -> **Connect**. Click **Generate password** and copy the host, port (4000), user (looks like `xxxxxxxx.root`) and password.
   - Ignore any `<CA_PATH>` field: TiDB Cloud uses Let's Encrypt certificates, which Java already trusts, so nothing needs downloading. TLS is still enforced (`sslMode=VERIFY_IDENTITY`).
   - You don't need to create a database; the app creates `mindease` on first start.
3. Your `DATABASE_URL` is:
   ```
   jdbc:mysql://HOST:4000/mindease?createDatabaseIfNotExist=true&sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3
   ```

## 2. App (Render)
1. Sign up at render.com with GitHub and allow access to this repository.
2. **New -> Blueprint**, pick this repo. Render reads `render.yaml`.
3. Fill in the prompted values: `DATABASE_URL`, `DATABASE_USER`, `DATABASE_PASSWORD` from step 1, `MINDEASE_ADMIN_EMAILS` (your email), and `ANTHROPIC_API_KEY` (leave blank or type `none` to run without AI).
   - Every service in `render.yaml` is `plan: free`. Render sometimes asks for a card for anti-fraud verification; it places a $1 hold that is reversed. Nothing is charged while the plan stays free.
4. Deploy. The first build takes about 5-10 minutes. Your site is at `https://mindease-XXXX.onrender.com`.

## 3. First run
1. Open the site, choose **Bring MindEase to my organization**, and sign up with the admin email. You land on the Platform page.
2. To try the member flow, join with code `DEMO2026` in a private window.
3. Before real members join: onboard real therapists (they apply at `/for-therapists`, you verify them on the Platform page), then set `MINDEASE_SEED_DEMO=false` in Render and unverify the demo therapists.

## Keep safe
- Render stores `MINDEASE_ENCRYPTION_KEY`. Copy it somewhere safe (a password manager). If it changes or is lost, encrypted check-ins and records become unreadable.
- Fill the hosting region (Render Singapore, TiDB region) into the Privacy Policy section 7.
