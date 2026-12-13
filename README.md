# TutorSlot · Tutor booking and learning tracker

Tutors publish small classes, manage attendance and share practice assignments. Students reserve or cancel seats and mark their practice complete.

**React 18 · Java 17 · Spring Boot 3 · Spring Data JPA · PostgreSQL · Flyway**

## What happens when two students book the last seat?

Java Basics has four students and five seats. Asha and Ravi both see **1 seat left** in separate browser sessions. In the recorded run, Ravi gets the seat and Asha sees **Class full**. The roster and PostgreSQL both show exactly five students.

[Full recording (36 seconds)](proof/last-seat-demo.mp4) · [Booking logic](backend/src/main/java/dev/tutorslot/ClassService.java#L58) · [Concurrency test](backend/src/test/java/dev/tutorslot/BookingWorkflowTest.java#L99) · [Run locally](#start-on-windows-with-sts)

![Two students try to reserve the final seat. The API returns 409 for Asha and 201 for Ravi. The tutor roster and pgAdmin then show five bookings.](proof/last-seat-preview.gif)

| Check | Recorded result | Evidence |
| --- | --- | --- |
| Starting class | 4 of 5 seats booked | [React dashboard](proof/studio.png) |
| Two booking requests | Ravi received `201 Created`. Asha received `409 Conflict` with code `CLASS_FULL`. | [HTTP responses](proof/booking-responses.json) |
| Tutor view | Ravi appears as the fifth student | [Final roster](proof/roster.png) |
| Database | 5 bookings, 5 distinct students, 0 seats left | [pgAdmin totals](proof/pgadmin-totals.png) · [Saved rows](proof/pgadmin-bookings.png) · [SQL](proof/verify-bookings.sql) |
| Integration tests | 2 passed in the recorded run | [Test report](proof/test-results.txt) · [Run the tests](#run-the-automated-tests) |

### How the transaction prevents overbooking

1. The [booking service](backend/src/main/java/dev/tutorslot/ClassService.java#L58) starts a `READ_COMMITTED` transaction. The [JPA repository](backend/src/main/java/dev/tutorslot/Lessons.java#L9) requests a `PESSIMISTIC_WRITE` lock on the class row.
2. Whichever request acquires the lock first checks for a duplicate, counts the bookings, saves the fifth booking and commits. The other request waits for that same row.
3. Once the second request acquires the lock, its count sees five committed bookings. Spring returns `409 Conflict`, and [React displays the message](frontend/src/Dialogs.jsx).
4. Cancellation locks the same row. A [unique constraint](backend/src/main/resources/db/migration/V1__schema.sql) also prevents a student from booking the same class twice.

The [integration test](backend/src/test/java/dev/tutorslot/BookingWorkflowTest.java#L99) holds the class row in a separate transaction and starts two HTTP requests. It waits until PostgreSQL reports two lock waiters before releasing the row, then checks both responses, the booking count and the roster. Either student can take the last seat.

## Start on Windows with STS

Use JDK 17 or 21, Spring Tool Suite, Node.js 22.12+ and PostgreSQL. Run commands from PowerShell in the extracted project unless indicated otherwise. Allow the first Maven and npm builds to download their dependencies.

### 1. Start the database

**With Docker Desktop**, run the following command from the project root.

```powershell
docker compose up -d --wait postgres pgadmin
```

**With PostgreSQL and pgAdmin already installed**, open Query Tool on your local PostgreSQL server as an administrator. For a fresh installation, run these statements separately with auto-commit enabled. Reuse an existing role or database if you have already created it.

```sql
CREATE ROLE tutorslot LOGIN PASSWORD 'tutorslot_local';
CREATE DATABASE tutorslot OWNER tutorslot;
CREATE DATABASE tutorslot_test OWNER tutorslot;
```

The local demo connects to database `tutorslot` at `localhost:5432` with the sample role and password above. For an existing database, set `DB_URL`, `DB_USER` and `DB_PASSWORD` under **STS → Run Configurations → Environment**. Use a JDBC URL such as `jdbc:postgresql://localhost:5432/tutorslot`. Keep personal credentials in the local run configuration.

### 2. Run the backend in STS

Select **File → Import → Maven → Existing Maven Projects**. Choose the **backend** folder that contains `pom.xml`, then click **Finish**. Choose **Run As → Spring Boot App**. The main class is `dev.tutorslot.TutorSlotApplication`. Wait for the startup message on port **8080**. Flyway creates the schema and loads local demo data on the first run.

You can also start the backend from a terminal inside `backend`.

```powershell
.\mvnw.cmd spring-boot:run
```

### 3. Run the React UI

Open a second PowerShell terminal at the project root. Run `npm.cmd ci` on first setup or when the lockfile changes.

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Open [TutorSlot on port 5173](http://127.0.0.1:5173). Select a demo account on the sign-in screen or create a student account. Vite forwards `/api` requests to Spring Boot. If you change the API port, set `$env:API_ORIGIN="http://127.0.0.1:8081"` to the new origin before starting Vite. Use `npm.cmd run build` for the production UI bundle.

| Demo account | Email | Role |
| --- | --- | --- |
| Mira Rao | mira@tutorslot.test | Tutor |
| Asha Nair | asha@tutorslot.test | Student A |
| Ravi Shah | ravi@tutorslot.test | Student B |

The shared demo password is `TutorSlot123!`. The default `demo` profile and these credentials are intended for a local demonstration. Registration creates student accounts. Login creates an HttpOnly, SameSite session cookie with a two-hour inactivity timeout. Sessions end on an API restart. Class times are displayed in the browser's local timezone.

## Try the demo

1. As **Mira**, open **Java Basics → View roster**. The fresh seed has four students and five seats. To publish another class, choose **Create class**.
2. Open **Asha** and **Ravi** in two separate browser profiles or different browsers. Ordinary tabs share a login cookie. Open Java Basics in both while the last seat is available, then click **Reserve seat** in both. One sees **Your seat is booked**, the other sees **Class full**. Filter the browser Network panel to `bookings` to inspect the responses.
3. As Mira, close the old roster, click **Refresh classes**, then reopen it. Check which student took the fifth seat.
4. **Inspect PostgreSQL.** If using Docker, open **http://127.0.0.1:5050** and sign in as `admin@tutorslot.test` with password `TutorSlotLocal123!`. Under **Servers → TutorSlot local → Databases**, select **tutorslot**. The database password is `tutorslot_local`. If using desktop pgAdmin, register your local server at `127.0.0.1:5432` with the database credentials from setup.
5. Right-click **tutorslot → Query Tool**. Execute the two statements in [verify-bookings.sql](proof/verify-bookings.sql) individually. The first shows capacity **5**, saved bookings **5**, distinct students **5**, seats left **0**. The second lists the five saved rows. Both queries select Mira's most recently created Java Basics demo.
6. To show cancellation, cancel from the winning student's account. Refresh from the other account and reserve the released seat.
7. To show the learning tracker immediately, select **Completed → Thinking in Algorithms** as Mira. Mark Asha **Present**, enter assignment instructions and choose **Share assignment**. As Asha, open **My bookings → Completed**, select the class and choose **Mark practice complete**. Reopen Mira's roster to see the completion. Booking and cancellation close at the scheduled start. Attendance and assignments open after the scheduled end.

**Repeat the demo later.** The initial class dates are relative to the first startup. With the local demo API running, execute `py proof/prepare_demo.py` from the project root to create a fresh five-seat class and reserve its first four seats through the API. It prints the new class title and preserves existing records. On macOS or Linux, use `python3` in place of `py`.

## Run the automated tests

The tests use real PostgreSQL and make HTTP requests to Spring Boot on a random port. Use a dedicated test database. Each run creates fresh fixtures.

For the **Docker test database**, run these commands from the project root.

```powershell
docker compose --profile test up -d --wait test-db
Set-Location backend
.\mvnw.cmd verify
```

For **local PostgreSQL** with `tutorslot_test` on port 5432, run these commands from the project root.

```powershell
Set-Location backend
$env:TEST_DB_URL="jdbc:postgresql://127.0.0.1:5432/tutorslot_test"
.\mvnw.cmd verify
```

Use `TEST_DB_USER` and `TEST_DB_PASSWORD` for non-default test credentials. The Docker test database uses port 5433. Use `bash ./mvnw verify` from `backend` on macOS/Linux. In STS, select `BookingWorkflowTest → Run As → JUnit Test` with the same database settings. The [GitHub Actions workflow](.github/workflows/verify.yml) runs the API tests and React build on each push or pull request.

| Test | What it verifies |
| --- | --- |
| `simultaneousStudentsContendForOneRemainingSeat` | Holds the class row and starts two booking requests. Waits until PostgreSQL observes two lock waiters, releases the row, checks 201 and 409, and verifies five saved bookings and five roster entries. Also checks duplicate booking rejection, cancellation and rebooking. |
| `attendanceAndPracticeRespectOwnershipEnrollmentAndTime` | Checks tutor ownership, roster privacy, timing, attendance persistence, assignment visibility and student completion. |

### Debug the transaction in STS

In STS, use **Debug As → Spring Boot App**. Put a breakpoint in `ClassController.book` and step into `ClassService.book`. Inspect the signed-in student, class ID, locked class, current booking count and saved booking ID. Use normal run mode for the timing demo.

[Spring Data JPA locking](https://docs.spring.io/spring-data/jpa/reference/jpa/locking.html) · [PostgreSQL transaction isolation](https://www.postgresql.org/docs/17/transaction-iso.html)

## Project map

| Path | Purpose |
| --- | --- |
| `backend/src/main/java/dev/tutorslot/` | REST controllers, transaction service, DTOs, entities, Spring Data JPA repositories, session identity and validation |
| `backend/src/main/resources/db/` | Versioned PostgreSQL schema and local seed data |
| `backend/src/test/` | PostgreSQL integration tests |
| `frontend/src/` | React studio, registration, login, class creation, booking, roster and practice forms |
| `proof/` | Recording, screenshots, API results, test summary, repeatable fixture script and verification SQL |
| `.github/workflows/verify.yml` | CI for both projects |

## REST endpoints

All paths begin with `/api`. Keep the session cookie and send `X-TutorSlot: 1` on writes. Use `Content-Type: application/json` with JSON bodies. React handles these automatically.

| Method | Path | Purpose |
| --- | --- | --- |
| POST | `/auth/register`, `/auth/login`, `/auth/logout` | Register a student, sign in or sign out |
| GET | `/auth/me` | Current user |
| GET / POST | `/classes` | List visible classes / publish as tutor |
| POST | `/classes/{id}/bookings` | Reserve a seat |
| DELETE | `/classes/{id}/bookings/me` | Cancel own booking |
| GET | `/classes/{id}/roster` | Tutor views own roster |
| PUT | `/classes/{id}/roster/{bookingId}` | Set UNMARKED, PRESENT or ABSENT |
| POST | `/classes/{id}/assignment` | Share one practice assignment |
| PUT | `/classes/{id}/assignment/completion` | Mark own practice complete |
