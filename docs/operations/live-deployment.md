# Public portfolio deployment

Deploy the React frontend and Java backend together as one Render Docker Web Service. The Dockerfile builds React, embeds its output in the Spring Boot JAR and runs Java 21 as a non-root user. No PostgreSQL service is needed.

1. Commit and push the reviewed code to your GitHub repository. Never commit `local-db.properties` or environment secrets.
2. In Render choose **New → Blueprint**, connect `Aliyank001/pharmacy-POS` and select the branch containing `render.yaml`.
3. Review the free `mediflow-demo` Web Service and create it. Alternatively use New → Web Service, Docker, repository root, `./Dockerfile`, health check `/api/health` and `SPRING_PROFILES_ACTIVE=portfolio-demo,live`.
4. Wait for the Docker build and successful health check. Open the assigned HTTPS `onrender.com` URL. No separate frontend URL or API URL is needed.
5. Check login, five initial bills, a new cash checkout, receipt printing, refresh reset and About project. Open an incognito window to check visitor isolation. Open `/sales` directly to check SPA routing.
6. Optional: add a custom domain in Render Settings and apply the DNS records Render provides. Render manages certificates and HTTP-to-HTTPS redirects.

## Public demo settings

The `live` profile binds to `0.0.0.0:$PORT`, accepts the managed proxy's forwarded HTTPS headers, enables Secure/HttpOnly/SameSite=Lax cookies and sets a 15-minute idle timeout. Spring Security supplies HSTS on HTTPS responses. HTTPS termination and HTTP redirects are provided by Render; do not expose this HTTP container directly to the internet or use untrusted forwarding proxies.

With `portfolio-demo,live`, the API admits at most 50 active sessions, expires sessions after one hour, permits 240 API requests per IP/minute and 10 login requests per IP/minute, and allows 100 mutation attempts per session (logout remains available). Rejections return JSON 429/503 and Retry-After. IP windows are bounded to 2,000 entries and expired windows are removed. These are demo limits, not a replacement for hosting-provider DDoS protection. Visitors behind the same public IP share its rate limit.

Keep **one instance**: workspaces and sessions live in that Java process. Restarting, deploying or sleeping discards them. Refresh resets only the current visitor's medicines, stock and sales. Other tabs sharing the same browser cookie share a workspace. Signup remains disabled.

Render Free sleeps after 15 minutes without inbound traffic; the next visitor waits for startup and logs in again. A paid instance avoids that sleep. Check current Render usage/plan limits before choosing a plan.

## Optional local container check

With Docker installed: `docker build -t mediflow-demo .` then `docker run --rm -p 8081:8080 -e SPRING_PROFILES_ACTIVE=portfolio-demo -e PORT=8080 -e SERVER_ADDRESS=0.0.0.0 mediflow-demo`. Open `http://localhost:8081`. The live profile requires HTTPS and Secure cookies, so use it behind a TLS proxy.

Official references: https://render.com/docs/docker, https://render.com/docs/tls, https://render.com/docs/free.
