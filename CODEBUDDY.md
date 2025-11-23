<!-- OPENSPEC:START -->
# OpenSpec Instructions

These instructions are for AI assistants working in this project.

Always open `@/openspec/AGENTS.md` when the request:
- Mentions planning or proposals (words like proposal, spec, change, plan)
- Introduces new capabilities, breaking changes, architecture shifts, or big performance/security work
- Sounds ambiguous and you need the authoritative spec before coding

Use `@/openspec/AGENTS.md` to learn:
- How to create and apply change proposals
- Spec format and conventions
- Project structure and guidelines

Keep this managed block so 'openspec update' can refresh the instructions.

<!-- OPENSPEC:END -->

# CODEBUDDY.md This file provides guidance to CodeBuddy Code when working with code in this repository.

## Common commands

This is a multi-module Maven project (Java 21, Spring Boot 3.5.x).

- Build all modules:
  - mvn -q -T 1C clean install
- Build without tests:
  - mvn -q -T 1C clean install -DskipTests
- Run unit tests for all modules:
  - mvn -q test
- Run a single test class:
  - mvn -q -Dtest=FullyQualifiedClassName test
- Run a single test method:
  - mvn -q -Dtest=FullyQualifiedClassName#methodName test
- Start an application module (Spring Boot):
  - mvn -q -pl yu-ai-code-mother-microservice/yu-ai-code-app spring-boot:run
  - For other services, replace the -pl target with the module path
- Launch via wrapper (recommended for consistent Maven version):
  - ./mvnw -q -T 1C clean install

Notes:
- Use -pl <module-path> to target a specific microservice when building or running.
- Java 21 toolchain required.

## Architecture overview

The repository contains two primary Maven structures:

1) Root application: yu-ai-code-mother (Spring Boot) — top-level pom.xml defines core dependencies including LangChain4j, LangGraph4j, Redis Session, Selenium, COS, Prometheus, MyBatis-Flex.

2) Microservices aggregator: yu-ai-code-mother-microservice (packaging=pom) — defines modules:
   - yu-ai-code-common: Shared utilities, constants, common configuration
   - yu-ai-code-model: Domain models and DTOs
   - yu-ai-code-client: External client integrations
   - yu-ai-code-user: User service
   - yu-ai-code-app: Application gateway/UI back-end
   - yu-ai-code-ai: AI workflow service (LangGraph4j/LangChain4j)
   - yu-ai-code-screenshot: Screenshot service (Selenium/WebDriver)

Dependency management:
- yu-ai-code-mother-microservice/pom.xml manages Spring Boot, Spring Cloud, Spring Cloud Alibaba, and Dubbo BOMs, compiling with Java 21.
- Root pom.xml adds additional cross-cutting dependencies (monitoring, caching, DB access, AI SDKs).

Key technologies and cross-cutting concerns:
- Authentication/Session: Spring Session backed by Redis
- Workflow/AI: LangGraph4j + LangChain4j (OpenAI starter, Reactor integration, Redis community starter)
- Data access: MyBatis-Flex with HikariCP
- Monitoring: Actuator + Micrometer Prometheus registry
- Caching: Caffeine local cache + Redis
- Docs/API: Knife4j OpenAPI3 starter
- Screenshot/Media: Selenium + WebDriverManager; COS for object storage

Service boundaries and interactions:
- yu-ai-code-app likely exposes REST APIs and coordinates calls to domain services
- yu-ai-code-ai hosts AI workflow execution and streaming responses
- yu-ai-code-screenshot provides rendering/screenshot capture endpoints
- Shared models and client libraries live in common/model/client modules to avoid duplication

Documentation linkage:
- Detailed system documentation is under docs/README.md, with per-topic design docs (architecture, API, security, performance, deployment, workflow, screenshot to code). Consult those for deeper implementation specifics.

## Development workflow tips specific to this repo

- Prefer using the Maven wrapper (./mvnw) available in the repo for consistent builds.
- Use -DskipTests during iterative compile cycles if tests are heavy; ensure tests pass in CI/local before committing.
- When working within a microservice module, run spring-boot:run with -pl pointing at that module to avoid building the entire aggregator.
- For API exploration and documentation, enable/visit Knife4j UI when the service is running (see module-specific configuration).

## Test scope

- Spring Boot tests reside per-module; execute tests module-wise using -pl to narrow scope:
  - mvn -q -pl yu-ai-code-mother-microservice/yu-ai-code-ai test

## Lint/format

- Java formatting/linting is handled by Maven plugins configured per module. If not present, rely on IDE inspections and formatters. No separate npm/yarn lint in this Java repo.

## Active Technologies
- Java 21 + Spring Boot 3.5.4, Spring Web MVC, Tencent Cloud COS SDK (002-homepage-image-upload-fix)
- Tencent Cloud COS (Object Storage Service) (002-homepage-image-upload-fix)

## Recent Changes
- 002-homepage-image-upload-fix: Added Java 21 + Spring Boot 3.5.4, Spring Web MVC, Tencent Cloud COS SDK
