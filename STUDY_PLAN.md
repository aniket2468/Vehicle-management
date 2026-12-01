# Vehicle Management: Study Plan

You learn the whole stack by building one project: a Spring Boot REST API that tracks **vehicles** and the
**weekly payments** made against each one.

**Done means:** the project is on GitHub, `mvn verify` passes, and you can explain every line.

---

## 0. How we work together (read this first)

The job posting says: *"make sure you can read and explain every line it writes."* So we follow one loop:

1. **Learn**: read the concept for about 30–45 min (links in each phase).
2. **Predict**: before any code is written, say what files and classes you think it needs.
3. **Build**: you write the code. I fill in the boilerplate and step in when you get stuck. Never paste code you can't explain.
4. **Explain-back**: answer the checkpoint questions at the end of the phase, out loud or in writing.
5. **Commit**: put the work on a feature branch, open a pull request, review it yourself, then merge.

If you can't answer a checkpoint question, the phase isn't done yet.

---

## 1. Your machine (checked on 2026-11-27)

| Tool | Status | Action |
|---|---|---|
| JDK 25 | ✅ installed | Use it for this project |
| Maven 3.10 | ⚠️ runs on **Java 27** (Homebrew) | Add `export JAVA_HOME=$(/usr/libexec/java_home -v 25)` to `~/.zshrc` |
| IntelliJ IDEA Ultimate 2026.2 | ✅ | Ultimate includes the HTTP Client, the Database tool and Spring support |
| Docker | ⚠️ installed but not running | Open Docker.app (Testcontainers needs it) |
| Git, GitHub CLI | ✅ logged in | — |
| Postman | ✅ | Optional. IntelliJ's HTTP Client does the same job |

The folder is currently a plain IntelliJ project (`src/Main.java`, `.iml`). In Phase 0 we replace it with a
proper Maven + Spring Boot project.

---

## 2. How to read a Spring Boot project (any project, including work)

Read in this order. It goes from "what is this?" to "how does a request flow?"

1. `README.md`: what the project is and how to run it.
2. `pom.xml`: the dependencies tell you the tech stack (web, JPA, Liquibase, Testcontainers…).
3. `*Application.java`: the entry point (`@SpringBootApplication`).
4. `src/main/resources/application.yml`: database URL, ports, profiles.
5. `src/main/resources/db/changelog/`: **the schema**. Read the tables before the Java code.
6. Package structure: we use **package-by-feature** (`vehicle/`, `payment/`), and each feature has:
   - `*Controller`: HTTP endpoints (the front door)
   - `*Service`: business rules and `@Transactional`
   - `*Repository`: database access (Spring Data JPA)
   - `*` entity: the JPA-mapped table
   - `dto/`: request/response records (what the JSON looks like)
7. `src/test/`: tests are the best documentation of intended behaviour.

**Trace one request end to end:** pick an endpoint and follow it with `Cmd+B`:
Controller → Service → Repository → SQL table. Do this on day one at a new job.

---

## 3. Domain model

```
vehicle                               payment
───────                               ───────
id              BIGINT PK             id            BIGINT PK
registration    VARCHAR UNIQUE        vehicle_id    BIGINT FK → vehicle.id
make, model     VARCHAR               amount        NUMERIC(12,2)   ← BigDecimal, never double
weekly_rate     NUMERIC(12,2)         week_start    DATE            ← LocalDate (a Monday)
start_date      DATE                  paid_at       TIMESTAMPTZ     ← Instant/OffsetDateTime
created_at      TIMESTAMPTZ           (several payments per week allowed)
```

Endpoints:
- `POST /api/vehicles`, `GET /api/vehicles`, `GET /api/vehicles/{id}`
- `POST /api/vehicles/{id}/payments`, `GET /api/vehicles/{id}/payments`
- `GET /api/vehicles/{id}/balance`: weeks elapsed × weekly rate − total paid = amount owed

---

## 4. Phases

### Phase 0: Setup (≈ ½ day)
- **Build:** fix `JAVA_HOME`, start Docker, `git init`, generate the project (IntelliJ → New Project → *Spring Boot*;
  Maven, Java 25, deps: Web, Validation, Data JPA, PostgreSQL Driver, Liquibase, Testcontainers),
  add `docker-compose.yml` for Postgres, create the GitHub repo.
- **Learn:** what Maven does (lifecycle: `compile → test → package → verify`), and what `pom.xml` and the Maven wrapper (`./mvnw`) are for.
- **IntelliJ:** Maven tool window, Project view, Terminal (`Alt+F12`).
- **Checkpoint:** What's the difference between `mvn test` and `mvn verify`? Why commit `mvnw`?

### Phase 1: Modern Java on the domain (≈ 2–3 days) — *no Spring yet*
- **Build:** plain Java classes plus `BalanceCalculator`: given a weekly rate, start date, today and a list of payments, return the amount owed.
  Use records, streams (`map`/`reduce` over `BigDecimal`), `Optional`, switch expressions (e.g. a `PaymentStatus` of `PAID / PARTIAL / MISSED`)
  and custom exceptions. Write JUnit 5 + AssertJ tests **first**.
- **Learn:** dev.java/learn: collections, generics, lambdas/streams, records, Optional, java.time.
  **Why BigDecimal:** `0.1 + 0.2 == 0.30000000000000004` in `double`. Binary floating point can't represent most
  decimal fractions exactly, so money drifts. Learn `setScale(2, RoundingMode.HALF_EVEN)`, and why you use
  `compareTo` instead of `equals` (`2.0` vs `2.00`). Always create from a String: `new BigDecimal("0.10")`.
  **java.time:** `LocalDate` (a date, no zone), `Instant` (a moment), `ZonedDateTime`, `ChronoUnit.WEEKS.between`,
  `TemporalAdjusters.previousOrSame(MONDAY)`, and injecting a `Clock` so tests don't depend on today.
- **IntelliJ:** `Cmd+Shift+T` (create/go to test), `Ctrl+Shift+R` (run test), postfix completion, the debugger.
- **Checkpoint:** Why `compareTo` for BigDecimal? Why inject a `Clock`? When should you *not* use `Optional`?

### Phase 2: SQL, PostgreSQL and Liquibase (≈ 2 days)
- **Build:** Liquibase changelog `001-create-vehicle.yaml` and `002-create-payment.yaml`, plus an index on `payment(vehicle_id)` and a
  view `vehicle_balance_v`. Set `spring.jpa.hibernate.ddl-auto=validate` so Hibernate *checks* the schema but never creates it.
- **Practice in IntelliJ's Database tool:** joins (vehicles with their payments), `LEFT JOIN` (vehicles with **no**
  payments), `GROUP BY` + `SUM`, `HAVING`, `EXPLAIN ANALYZE` with and without the index, and a `BEGIN … ROLLBACK` transaction.
- **Learn:** postgresql.org/docs/current/tutorial.html. Why use migrations: the schema is versioned, reviewed in pull requests,
  identical in every environment, and never changed by hand. **Never edit a changeset that has already run; add a new one.**
- **Checkpoint:** What's in the `databasechangelog` table? Why not `ddl-auto=update` in production?

### Phase 3: Spring core, JPA and @Transactional (≈ 2–3 days)
- **Build:** `Vehicle` and `Payment` entities, `VehicleRepository`, `PaymentRepository` and `VehicleService`.
- **Learn:** dependency injection (constructor injection only), beans, `@Service`/`@Repository`, the JPA entity lifecycle,
  `@ManyToOne(fetch = LAZY)`, the N+1 problem, and `@Transactional` (why it goes on the service, `readOnly = true`, and why
  calling a `@Transactional` method *from the same class* skips the proxy).
- **IntelliJ:** turn on SQL logging, and use the Spring tool window to see beans and endpoints.
- **Checkpoint:** What happens to a change to a managed entity at commit without calling `save()`? What is N+1?

### Phase 4: REST API, validation and errors (≈ 2–3 days)
- **Build:** controllers, request/response DTOs as records, `@Valid` with `@NotBlank`, `@Positive`, `@Digits(integer=10, fraction=2)`,
  and `@RestControllerAdvice` returning `ProblemDetail` (RFC 9457) for 400/404/409.
- **Learn:** HTTP methods (safe/idempotent), status codes (200, 201 + `Location`, 204, 400, 404, 409, 500), and JSON.
  Why DTOs instead of exposing entities.
- **IntelliJ:** a `requests.http` file in the HTTP Client. Also try the same calls with `curl` in the terminal.
- **Checkpoint:** Is POST idempotent? PUT? When is it 409 rather than 400? Why not return the entity directly?

### Phase 5: Testing properly (≈ 2–3 days)
- **Build:**
  - Unit: the service with Mockito, plus the calculator (already done).
  - Slice: `@WebMvcTest` for a controller (validation and error JSON).
  - Integration: `@SpringBootTest` + **Testcontainers** PostgreSQL. This runs the real Liquibase migrations and makes real HTTP calls.
  - Configure Surefire (`*Test`) and Failsafe (`*IT`) so `mvn verify` runs both.
- **Learn:** java.testcontainers.org, the AssertJ docs, and the test pyramid. Why H2 isn't good enough (a different SQL dialect).
- **IntelliJ:** run with coverage, rerun failed tests, debug a test.
- **Checkpoint:** What does Testcontainers do at startup? Unit tests vs integration tests: what does each catch?

### Phase 6: Git like a professional (throughout, plus ½ day of exercises)
- One branch per phase: `feature/phase-2-liquibase`. Open a pull request with `gh pr create`, review your own diff, then merge.
- **Exercises:** create a merge conflict on purpose and resolve it in IntelliJ's 3-way merge tool. Use `git rebase main`,
  interactive rebase to squash commits (run it in IntelliJ's Git log), `git stash`, `git reflog` (your undo button), and `git commit --amend`.
- **Checkpoint:** merge vs rebase: when do you use each? Why never rebase a shared branch?

### Phase 7: Polish and nice-to-haves
- README with run instructions, GitHub Actions running `mvn verify`, and pagination on `GET /payments`.
- Optional: a tiny React + TypeScript page (Vite) that lists vehicles and their balances by calling your API.

---

## 5. IntelliJ IDEA: shortcuts that matter (macOS keymap)

> First, the one shortcut you need: **`Cmd+Shift+A` (Find Action)**. Type what you want ("reformat", "git blame") and it
> shows the command *and its shortcut*. Install the **Key Promoter X** plugin: it tells you when you clicked
> something that has a shortcut.
> F-keys: on a Mac, either hold `fn` or turn on *System Settings → Keyboard → "Use F1, F2… as standard function keys"*.

### Navigation (you'll use these 100× a day)
| Shortcut | What it does |
|---|---|
| `Shift Shift` | Search everywhere |
| `Cmd+O` / `Cmd+Shift+O` / `Cmd+Alt+O` | Go to class / file / symbol |
| `Cmd+E` / `Cmd+Shift+E` | Recent files / recent locations |
| `Cmd+B` or `Cmd+Click` | Go to declaration |
| `Cmd+Alt+B` | Go to implementation (interface → class) |
| `Alt+F7` | Find usages |
| `Cmd+[` / `Cmd+]` | Back / forward (pairs with `Cmd+B`) |
| `Cmd+F12` | File structure (methods in this file) |
| `Ctrl+H` | Type hierarchy |
| `Cmd+Shift+T` | Jump between a class and its test (offers to create one) |
| `Cmd+Shift+F` / `Cmd+Shift+R` | Find / replace in the whole project |
| `F2` / `Shift+F2` | Next / previous error |

### Editing
| Shortcut | What it does |
|---|---|
| **`Alt+Enter`** | **Quick fix / intention.** When something is red or yellow, press this first |
| `Cmd+N` | Generate: constructor, equals/hashCode, test methods |
| `Ctrl+Space` / `Ctrl+Shift+Space` | Basic / smart completion |
| `Cmd+P` | Parameter info |
| `F1` / `Alt+Space` | Quick documentation / quick definition popup |
| `Alt+Up` / `Alt+Down` | Expand / shrink selection (very useful) |
| `Ctrl+G` / `Ctrl+Cmd+G` | Add next occurrence / all occurrences (multi-cursor) |
| `Alt+Shift+Click` | Add a cursor anywhere |
| `Cmd+D` / `Cmd+Backspace` | Duplicate line / delete line |
| `Alt+Shift+Up/Down` | Move line up / down |
| `Cmd+/` / `Cmd+Alt+/` | Line / block comment |
| `Cmd+Alt+L` / `Ctrl+Alt+O` | Reformat / optimize imports |
| `Cmd+Shift+V` | Paste from clipboard history |

### Refactoring (safe: IntelliJ updates every usage for you)
| Shortcut | What it does |
|---|---|
| `Shift+F6` | Rename |
| `Cmd+Alt+V` / `Cmd+Alt+C` / `Cmd+Alt+F` | Extract variable / constant / field |
| `Cmd+Alt+M` | Extract method |
| `Cmd+Alt+P` | Extract parameter |
| `Cmd+Alt+N` | Inline |
| `F6` | Move class to another package |
| `Ctrl+T` | Refactor This (menu of everything) |

### Running, testing and debugging
| Shortcut | What it does |
|---|---|
| `Ctrl+Shift+R` / `Ctrl+Shift+D` | Run / debug the test or main method under the cursor |
| `Ctrl+R` / `Ctrl+D` | Re-run / debug the last configuration |
| `Cmd+F2` | Stop |
| `Cmd+F8` | Toggle breakpoint (right-click it to add a **condition**) |
| `F8` / `F7` / `Shift+F8` | Step over / into / out |
| `Alt+F9` | Run to cursor |
| `Alt+F8` | **Evaluate expression** (run any code at a breakpoint) |
| `Cmd+Alt+R` | Resume |

### Windows and Git
| Shortcut | What it does |
|---|---|
| `Cmd+1` | Project tree (`Esc` returns to the editor) |
| `Alt+F12` | Terminal |
| `Cmd+Shift+F12` | Maximize editor (hide all windows) |
| `Cmd+9` | Git log |
| `Cmd+K` / `Cmd+Shift+K` / `Cmd+T` | Commit / push / pull (update) |
| `Cmd+Alt+Z` | Roll back changes in the selection |
| Right-click in the gutter → *Annotate with Git Blame* | Who changed this line and why |

### Postfix completion and live templates (type, then `Tab`)
- `psvm` → `main` method · `sout` → `System.out.println` · `fori` / `iter` → loops
- `expr.var` → declare a variable · `expr.if` · `expr.notnull` · `list.for` · `expr.return` · `expr.sout`
- Make your own: Settings → Editor → Live Templates (e.g. `test` → a JUnit `@Test void …() {}` stub)

### Settings worth turning on (`Cmd+,`)
- **Tools → Actions on Save:** reformat code and optimize imports.
- **Editor → General → Auto Import:** add unambiguous imports on the fly and optimize imports on the fly.
- **Build → Build Tools → Maven → Runner:** JRE = JDK 25. **Project Structure (`Cmd+;`)** → SDK 25, language level 25.
- **Editor → Inlay Hints:** keep the parameter-name hints (they help when reading code).

### Lifesavers most people learn too late
- **Local History** (right-click a file → *Local History → Show History*): every save is kept, even without Git.
- **Database tool window:** connect to your Postgres to browse tables, run SQL with autocomplete, and view data.
- **HTTP Client:** `.http` files you commit alongside the code. Better than Postman for a team.
- **Services window (`Cmd+8`):** start and stop Spring Boot apps and Docker containers in one place.
- **Analyze → Data Flow to Here:** "where does this value come from?" Great for reading unfamiliar code.
- **Debugger "Evaluate Expression":** test a stream pipeline live instead of adding print statements.
- **Scratch files** (`Cmd+Shift+N`): try out a Java snippet or SQL query without touching the project.

---

## 6. Priorities if time is short
1. **BigDecimal and java.time**: the team named these two explicitly. Know the *why*.
2. **Controller → Service → Repository** flow and `@Transactional`.
3. **Liquibase**: schema changes go in new changesets only.
4. **Testing**: AssertJ fluency and one solid Testcontainers test.
5. **Git**: branch → pull request → rebase → resolve conflicts.
6. IntelliJ: `Alt+Enter`, `Cmd+B`, `Alt+F7`, `Shift Shift`, the debugger. Those five carry you.
