<div align="center">

# 🎯 BankFlow — Interview Prep

**Everything you need to confidently talk about this project — in plain English.**

_Click any ▸ question to reveal the answer. Read it top to bottom once, then use it as flashcards._

</div>

---

## 🗣 Your 30-second pitch (memorize this)

> "BankFlow is a digital banking platform I built as **five independent backend services** —
> accounts, transfers, notifications, plus a gateway and a service registry — with an
> **Angular front end**. When you send money, it's not one simple database update: the transfer
> service talks to the account service to move funds, and if anything fails halfway through, it
> **automatically reverses** so no money is ever lost. It runs in **Docker**, and every code
> change is **automatically tested** before it can merge."

That's it. If you can say that naturally, you've passed the first filter. Everything below is
so you can go deeper when they ask "tell me more about X."

---

## 🧠 The big picture (understand this one diagram)

```
   You (browser)
       │
       ▼
  ┌─────────────┐   The ONE front door. Checks your login pass (JWT),
  │ API Gateway │   blocks anyone without it, and forwards you on.
  └─────────────┘
       │
   ┌───┴───────────────┬────────────────────┐
   ▼                   ▼                    ▼
┌─────────┐      ┌──────────┐        ┌──────────────┐
│ Account │◄─────│ Transfer │        │ Notification │
│ service │      │ service  │───────▶│ service      │
└─────────┘      └──────────┘  event └──────────────┘
   │                  │                    │
   ▼                  ▼                    ▼
 MySQL              MySQL                MySQL      (each service owns its own database)
        \            │            /
         \           ▼           /
          ───────▶ Redis ◄───────    (shared: caching, rate-limiting, messaging)
```

**Why split into 5 services instead of 1 big app?** That's the #1 question. Answer below. 👇

---

## 📚 Plain-English glossary (every buzzword on your resume)

<details>
<summary><b>▸ What is a "microservice"? Why did you use them?</b></summary>

<br>

A **microservice** is a small app that does *one job* and runs on its own. Instead of one giant
program that does accounts + transfers + notifications, I split it into three separate programs
that talk to each other over the network.

**Why it's good (what to say):**
- Each piece can be **updated or restarted** without touching the others.
- If the notification service crashes, **money still moves** — the others keep working.
- Different pieces can be **scaled independently** (e.g. run 3 copies of the busy transfer service).

**The honest trade-off (say this to sound senior):** microservices add complexity — now you have
network calls that can fail, so you need things like retries and circuit breakers. For a real tiny
app a single program ("monolith") is often simpler. I used microservices here specifically to
practice the patterns banks actually use.

</details>

<details>
<summary><b>▸ What is JWT? How does your login work?</b></summary>

<br>

**JWT = JSON Web Token.** Think of it as a **tamper-proof wristband** you get at a concert. When
you log in, the account service checks your password and hands you a token. For every request
after that, you show the token instead of your password.

**How it flows in BankFlow:**
1. You log in → **account service** checks your password (stored **hashed** with BCrypt, never in
   plain text) → hands you a signed JWT.
2. Every later request carries that token. The **gateway** checks the signature. If it's fake or
   expired → **401 Unauthorized**, request rejected before it reaches any service.
3. If valid, the gateway reads *who you are* from the token and forwards your user id to the
   service behind it.

**The clever security bit (mention this):** the gateway **strips** any user-id header the browser
tries to send, and sets it *itself* from the verified token. So a hacker can't just claim "I'm
user 5" — the identity always comes from the signed token, never from the client.

</details>

<details>
<summary><b>▸ What is an "API Gateway"? Why have one?</b></summary>

<br>

The **gateway** is the single front door to all services. The browser never talks to the account
or transfer service directly — everything goes through the gateway first.

**What it does for BankFlow:**
- **Checks the JWT** once, in one place, so every service behind it can trust the request.
- **Routes** each request to the right service (`/api/transfers` → transfer service, etc.).
- **Rate-limits** — stops one user from hammering the system with thousands of requests.
- Handles **CORS** (lets the Angular app on port 4200 call the API safely).

**One-line answer:** "It's the single secured entry point — auth, routing and rate-limiting live
there, so the individual services stay simple."

</details>

<details>
<summary><b>▸ What is Redis and how do you use it? (you use it 3 ways!)</b></summary>

<br>

**Redis** is a super-fast in-memory data store. Because it lives in RAM, reads/writes take
*microseconds*. I use it for **three** different jobs — a great thing to list in an interview:

1. **Caching** — account lookups are saved in Redis for 60 seconds, so repeated reads don't hit
   the slower MySQL database every time.
2. **Rate limiting** — the gateway uses Redis to count each user's requests and block abuse.
3. **Messaging (pub/sub)** — when a transfer completes, the transfer service **publishes** an
   event to Redis; the notification service is **subscribed** and reacts to it.

**Bonus point to mention:** my cache is "**fail-open**" — if Redis ever goes down, the app falls
back to reading MySQL instead of crashing. A cache outage should never take the bank down.

</details>

<details>
<summary><b>▸ What is the "saga pattern" / compensation? (⭐ your best story)</b></summary>

<br>

This is the **most impressive part** of the project. Learn it well.

**The problem:** A transfer is really *two* steps in *two* different services' databases —
take money out of account A, put it into account B. Normally a database "transaction" makes two
steps all-or-nothing. But here the two steps are in **separate services**, so a single database
transaction can't cover both. What if step 1 works and step 2 fails? Money vanishes. 💀

**My solution — the saga pattern:**
1. **Debit** the sender (take the money out). ✅
2. **Credit** the receiver (put the money in). ✅
3. If step 2 fails → run a **compensating action**: **credit the money back** to the sender, and
   mark the transfer `REVERSED`.

So the system always ends up **consistent** — either the money fully moved, or it's fully back
where it started. No money is ever created or destroyed.

**Say it like this:** "Because a transfer spans two services, I can't use one database transaction,
so I used the **saga pattern** — a compensating transaction that refunds the sender if the second
leg fails. It's how you keep data consistent across microservices."

</details>

<details>
<summary><b>▸ What are "circuit breakers" and "retries"?</b></summary>

<br>

These make the app **resilient** — able to survive when a service it depends on is slow or down.
I used a library called **Resilience4j**.

**Retry:** if the transfer service calls the account service and it fails due to a temporary
blip, it **tries again** a couple more times (with a short, growing delay) before giving up.
Many failures are momentary — a retry quietly fixes them.

**Circuit breaker:** picture the breaker in your home's electrical panel. If the account service
keeps failing, the breaker **"trips"** — for the next few seconds the transfer service stops even
trying and **fails fast** instead of piling up thousands of stuck requests. After a cooldown it
carefully tests whether the service recovered, then closes again.

**Why it matters:** without this, one slow service can freeze the whole system (a "cascading
failure"). The breaker **contains the damage**.

</details>

<details>
<summary><b>▸ What is "service discovery" / Eureka? What's load balancing?</b></summary>

<br>

In the cloud, services move around and get new addresses — you can't hard-code them. **Eureka**
is a **phone book** (a "service registry"): every service registers itself, and when the transfer
service wants the account service, it asks Eureka "where is it right now?"

**Load balancing:** if I run *three copies* of the account service for capacity, Eureka knows all
three, and the calls get **spread across them** automatically. That's client-side load balancing.

**One-liner:** "Eureka is the registry where services find each other by name instead of by
hard-coded address, which also gives me load balancing across multiple instances."

</details>

<details>
<summary><b>▸ Why a separate database per service?</b></summary>

<br>

Each service owns its **own** MySQL database (`bankflow_accounts`, `bankflow_transfers`,
`bankflow_notifications`). Services never reach into each other's database — they only talk
through APIs.

**Why:** it keeps them truly independent. The transfer service can change how it stores transfers
without breaking anyone else. If they shared one database, a change in one could silently break
another — you'd have a "distributed monolith," the worst of both worlds.

</details>

<details>
<summary><b>▸ What is Docker? What is Docker Compose?</b></summary>

<br>

**Docker** packages an app *plus everything it needs to run* into a **container** — a sealed box
that runs the same on my laptop, a teammate's Mac, or a cloud server. Solves "but it works on my
machine."

**Docker Compose** is one file (`docker-compose.yml`) that describes *all* my containers — the 5
services, MySQL, Redis, and the web app — so a single command, `docker compose up`, starts the
entire platform wired together.

**One-liner:** "Every service has a Dockerfile, and Compose brings the whole stack up with one
command."

</details>

<details>
<summary><b>▸ What is CI / GitHub Actions?</b></summary>

<br>

**CI = Continuous Integration.** Every time I push code, **GitHub Actions** automatically:
1. builds the backend and **runs all the tests**,
2. builds the Angular app,
3. builds all the Docker images.

If **any** step fails, the change is flagged and shouldn't be merged. It's an automatic
quality gate so broken code never reaches the main branch. That green ✓ badge on the repo is this
running.

</details>

---

## 🎤 Likely interview questions (rehearse these out loud)

<details>
<summary><b>▸ "Walk me through what happens when a user sends money."</b></summary>

<br>

1. The Angular app sends the request to the **gateway** with the user's JWT.
2. The gateway **verifies the token**, then routes it to the **transfer service** with the
   verified user id.
3. The transfer service calls the **account service** to **debit** the sender. (These calls are
   wrapped in retries + a circuit breaker.)
4. It checks the sender **actually owns** that account — if not, it refunds and rejects.
5. It calls the account service again to **credit** the receiver.
6. **If the credit fails**, it runs the **compensating action** — credits the money back to the
   sender and marks the transfer `REVERSED`.
7. On success, it saves the transfer and **publishes an event to Redis**.
8. The **notification service**, subscribed to Redis, picks up that event and creates
   "money sent" / "money received" notifications — all **without slowing down the transfer**.

</details>

<details>
<summary><b>▸ "What was the hardest part / what are you most proud of?"</b></summary>

<br>

"Keeping data consistent across services during a transfer. A transfer touches two accounts in a
service I call over the network, so I couldn't rely on a single database transaction. I implemented
the **saga pattern** — if the second step fails, a **compensating transaction** refunds the first.
I also added a **pessimistic lock** on the account row during balance changes so two transfers
hitting the same account at the same time can't corrupt the balance with a race condition. Getting
those two things right is what makes it behave like real banking software."

</details>

<details>
<summary><b>▸ "How do you prevent two transfers from messing up the same balance?"</b></summary>

<br>

"When I change a balance, I load the account row with a **pessimistic write lock**
(`SELECT ... FOR UPDATE`). That forces two transfers on the same account to happen **one at a
time** instead of both reading the old balance and overwriting each other — which would let money
appear or disappear. It's the classic fix for a **read-modify-write race condition**."

</details>

<details>
<summary><b>▸ "How is it secured?"</b></summary>

<br>

- Passwords are **hashed with BCrypt**, never stored in plain text.
- Login returns a **signed JWT**; the **gateway validates it** on every request.
- The gateway **strips client-supplied identity headers** and sets the user id itself from the
  verified token, so identity can't be spoofed.
- The internal balance-changing endpoints are **not exposed** through the gateway — they're only
  reachable service-to-service.
- The gateway **rate-limits** requests to prevent abuse.

</details>

<details>
<summary><b>▸ "What would you improve / add next?"</b></summary>

<br>

Great to have an honest answer here — it shows maturity:
- **Deploy it to Azure** so it has a live public URL (Container Apps + managed MySQL & Redis).
- Add a **message broker like Kafka or RabbitMQ** instead of Redis pub/sub for guaranteed
  delivery of events (Redis pub/sub is fire-and-forget).
- Add **integration tests** that spin up real MySQL/Redis (using Testcontainers), not just unit
  tests.
- Add **distributed tracing** (e.g. tracing a single request across all services).
- Move JWT secrets into a proper **secrets manager**.

</details>

<details>
<summary><b>▸ "Why Redis pub/sub and not Kafka?" (a trap — know the trade-off)</b></summary>

<br>

"For this project Redis pub/sub was simple and I was already using Redis. But it's **fire-and-
forget** — if the notification service is down when the event fires, that event is **lost**. For a
real bank I'd use **Kafka or RabbitMQ**, which **persist** messages and can redeliver them. I chose
Redis deliberately to keep the stack small, and I made notifications **non-critical** — a lost
notification never affects the actual money movement, which is the part that must be correct."

That answer shows you understand the limitation *and* made a conscious choice. Interviewers love
that.

</details>

---

## ⚡ Quick facts cheat-sheet

| They ask… | You say… |
| --- | --- |
| Language / framework | Java 17, Spring Boot 3, Spring Cloud |
| Frontend | Angular 17 (standalone components, reactive forms) |
| How many services | 5 — gateway, discovery, accounts, transfers, notifications |
| Database | MySQL — **one per service** |
| Caching / messaging | Redis — caching, rate-limiting, and pub/sub |
| Auth | JWT, validated at the gateway; BCrypt-hashed passwords |
| Resilience | Resilience4j circuit breakers + retries; saga compensation |
| Concurrency safety | Pessimistic DB locks on balance changes |
| Packaging | Docker + Docker Compose |
| Testing / CI | JUnit + Mockito unit tests, GitHub Actions on every push |
| API docs | Swagger / OpenAPI on each service |

---

## ✅ Before the interview

1. **Run it once** (`docker compose up --build`) and click through the app so it's fresh in memory.
2. Say the **30-second pitch** out loud 3 times.
3. Be able to **draw the big-picture diagram** on a whiteboard from memory.
4. Pick your **one proud story** (the saga/compensation) and be able to tell it in 60 seconds.
5. It's okay to say **"I don't know, but here's how I'd find out."** Honesty beats bluffing.

**You built this. You can explain it. Go get the offer. 🚀**
