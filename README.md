# Java Contract Drift Tests

A Java AQA portfolio project for detecting API contract drift before a changed response reaches consumers.

The repository contains a small quote service as a deterministic system under test. The automation does more than compare status codes: it generates boundary-heavy data, validates JSON Schema, checks business invariants, compares the HTTP response with PostgreSQL, reports structural drift with JSON pointers, and reduces a complex failure to a minimal replayable payload.

## The three tests

### 1. Generated boundary cases must satisfy three independent oracles

The suite uses jqwik generators to create 80 valid quote requests containing:

- quantities near the lower and upper limits
- multiple countries and currencies
- no coupon, a normal discount, or a 99% edge-case discount
- one to five catalog items
- random customer identifiers

Every response is checked against three independent sources of truth:

1. JSON Schema: required fields, types, formats, limits, enums, and additional fields
2. Semantic oracle: line totals, subtotal, discount bounds, and final total arithmetic
3. PostgreSQL: the public response must match the committed entity

A defect can therefore be found even when the response still has valid JSON and returns `201`.

### 2. A breaking release produces an exact drift report

The deterministic `breaking-v2` variant simulates three realistic compatibility defects:

- `requestFingerprint` is removed
- `totalCents` is renamed to `amountCents`
- `currency` changes from a string to an object

The test first proves that the response violates the approved JSON Schema. It then generates a machine-readable report such as:

```json
{
  "pointer": "/currency",
  "category": "TYPE_CHANGED",
  "expected": "string",
  "actual": "object"
}
```

The complete report is saved to:

```text
target/contract-drift/breaking-v2-report.json
```

### 3. A large failure is reduced to a minimal replay case

The `rounding-bug` variant simulates a response/database mismatch that appears only for a specific combination:

- country is `DE`
- coupon is `EDGE99`
- at least one quantity is 2 or greater

The test begins with a noisy request containing three products and large quantities. A delta-debugging-style minimizer repeatedly removes data while checking whether the defect still exists.

The final payload contains only the information required to reproduce the problem. The suite saves:

```text
target/contract-failures/minimal-counterexample.json
target/contract-failures/replay.sh
```

This gives a developer a small JSON dataset and a ready-to-run HTTP replay command instead of a long random test log.

## Stack

- Java 17
- Spring Boot
- JUnit Jupiter
- REST Assured
- jqwik
- JSON Schema Validator
- PostgreSQL
- Testcontainers
- AssertJ
- Allure
- Maven
- GitHub Actions

## Architecture

```text
jqwik generators
      |
      v
REST Assured API client
      |
      v
Spring Boot quote API -----> PostgreSQL in Testcontainers
      |
      +-----> JSON Schema oracle
      +-----> semantic arithmetic oracle
      +-----> database consistency oracle
      +-----> structural drift detector
      +-----> counterexample minimizer
```

The special response variants exist only to make contract failures deterministic inside a standalone portfolio repository. In a real project, the same test clients and oracles would run against deployed service versions or pull-request environments.

## Requirements

- JDK 17 or newer
- Maven 3.9+
- Docker-compatible runtime

Docker is required because the integration suite starts a temporary PostgreSQL database with Testcontainers.

## Run

```bash
mvn clean test
```

## Allure report

```bash
mvn allure:serve
```

## Generated artifacts

After the suite runs, inspect:

```text
target/allure-results
target/contract-drift/breaking-v2-report.json
target/contract-failures/minimal-counterexample.json
target/contract-failures/replay.sh
```

## Main files

```text
src/test/java/com/qanycom/contractdrift/ContractDriftTest.java
src/test/java/com/qanycom/contractdrift/generator/QuoteRequestArbitraries.java
src/test/java/com/qanycom/contractdrift/contract/StructuralContractDriftDetector.java
src/test/java/com/qanycom/contractdrift/support/CounterexampleMinimizer.java
src/test/resources/schemas/quote-response.schema.json
```

## Suggested GitHub repository description

> Java API automation that detects JSON contract drift, validates generated boundary cases against PostgreSQL, and saves minimized replayable counterexamples.

## Interview explanation

> I built this project to demonstrate that API automation can verify more than a status code and several fields. The first test generates boundary-rich requests and checks each response against JSON Schema, semantic calculations, and the database. The second simulates a breaking release and reports removed, renamed, and type-changed fields using JSON pointers. The third finds a response/database mismatch, minimizes the original request, and stores a small replayable dataset for developers.
