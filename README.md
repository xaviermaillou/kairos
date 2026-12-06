# Kairos backend

This repository contains the first version of the Kairos backend and domain model.
It uses Java 21 records, Spring Boot 3, PostgreSQL, Liquibase and Maven.

## Current scope

- Immutable domain objects for job offers, applications, interview steps and received emails
- Proposed, applied or rejected application events
- Typed application changes and an event history model
- PostgreSQL persistence for applications and job offer snapshots
- An API endpoint for changing an application's status
- A Spring Boot application with a health endpoint

The domain sources are under `src/main/java/com/kairos/domain`.

## Requirements

- JDK 21
- Maven 3.9 or later

## Build and test

```bash
mvn test
```

## Run locally

```bash
mvn spring-boot:run
```

Once the application is running, check its health with:

```bash
curl http://localhost:8080/api/health
```

The endpoint returns:

```json
[
  {"source":"application","result":1},
  {"source":"database","result":1}
]
```

## Run with Docker Compose

Java and Maven do not need to be installed on the host when the application is
run in containers.

```bash
docker compose up --build
```

Then check the health endpoint:

```bash
curl http://localhost:8080/api/health
```

PostgreSQL is available on port `5432` with the development database, user and
password all named `kairos`. Its data is stored in the `postgres-data` volume.

The Compose configuration activates the `dev` Spring profile. On startup, an
idempotent seeder creates a sample user, 11 companies, 21 offers with snapshots,
three sample applications and an interview step. It adds missing demo records
to existing development databases without replacing existing records.
The sample application ID is:

```text
50000000-0000-0000-0000-000000000001
```

All seeded applications can be listed with:

```bash
curl http://localhost:8080/api/applications
```

`GET /api/job-offers` lists offers with a snapshot. Each item contains
`id` (the offer ID), `snapshotId`, `title`, `companyName`, and `location`.
The current snapshot is the latest by capture time, with snapshot ID as a
tie-breaker.

Create an application using the seeded user and offer snapshot:

```bash
curl -i -X POST http://localhost:8080/api/applications \
  -H 'Content-Type: application/json' \
  -d '{"userId":"10000000-0000-0000-0000-000000000001", "jobOfferSnapshotId":"40000000-0000-0000-0000-000000000001", "sentAt":"2026-11-07T09:00:00Z", "channel":"CAREER_PAGE"}'
```

The response is `201 Created` with a JSON body containing only the new ID:

```json
{"id":"550e8400-e29b-41d4-a716-446655440000"}
```

The initial status is `SENT` and its result is unset. `channel` is optional;
the user and snapshot must already exist. Missing or unknown references return 400.

`DELETE /api/applications/{id}` and
`DELETE /api/applications/{applicationId}/steps/{stepId}` return `204` and
mark the resource as deleted. Deleted resources are hidden from normal reads;
repeating the deletion returns `404`. Deleting an application also hides its
steps. Records and events remain in the database; no automatic cleanup or
restore endpoint is implemented yet.

It can be changed with:

```bash
curl -X PATCH http://localhost:8080/api/applications/50000000-0000-0000-0000-000000000001/status \
  -H 'Content-Type: application/json' \
  -d '{"status":"ONGOING"}'
```

The seeded application also contains a scheduled step with this ID:

```text
60000000-0000-0000-0000-000000000001
```

It can be replaced with:

```bash
curl -X PUT \
  http://localhost:8080/api/applications/50000000-0000-0000-0000-000000000001/steps/60000000-0000-0000-0000-000000000001 \
  -H 'Content-Type: application/json' \
  -d '{
    "type": "INTERVIEW",
    "title": "HR interview",
    "objective": "Discuss the role and mutual expectations.",
    "format": "VIDEO_CALL",
    "scheduledAt": "2026-11-10T09:00:00Z",
    "participants": ["Alice Recruiter"],
    "practicalInformation": "Video link sent by email.",
    "preparationNotes": "Prepare a concise career overview.",
    "debrief": "Positive conversation.",
    "status": "COMPLETED"
  }'
```

Steps are listed by scheduled date (earliest first), with unscheduled steps last.

A new step can be added with:

```bash
curl -X POST \
  http://localhost:8080/api/applications/50000000-0000-0000-0000-000000000001/steps \
  -H 'Content-Type: application/json' \
  -d '{
    "type": "TECHNICAL_TEST",
    "title": "Java exercise",
    "format": "TAKE_HOME",
    "status": "TO_SCHEDULE"
  }'
```

Stop the application with `Ctrl+C`, then remove its container with:

```bash
docker compose down
```
