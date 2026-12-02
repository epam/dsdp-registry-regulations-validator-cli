# AGENTS.md

This file provides guidance to agentic coding agents working in this repository.

> Global code style, Javadoc rules, environment-config policy, Git conventions, and prohibited
> operations are defined in the user/project-level CLAUDE.md / AGENTS.md files. This file covers
> only what is specific to this CLI utility.

## Overview

Registry Regulations Validator CLI is a command-line utility for:
1. **Validating** registry regulation files (BPMN, DMN, Liquibase, forms, etc.) against predefined rules
2. **Planning** changes to OpenShift secrets
3. **Saving** and persisting file state securely

Single Maven module, Spring Boot 4.1.x, Java 21, Spring Shell CLI framework.

## Build & Test Commands

```shell
# Full build: compile + unit tests + integration tests + JaCoCo coverage check (80% per package)
mvn verify

# Build the runnable jar without running tests
mvn package -DskipTests

# Unit tests only (src/test/java, *Test.java)
mvn test

# Integration tests only (src/it/java, *IT.java) — Failsafe runs them in the verify phase
mvn failsafe:integration-test

# Run a single unit test class
mvn test -Dtest=HelpCommandTest

# Run a single unit test method
mvn test -Dtest=HelpCommandTest#methodName

# Run a single integration test class
mvn verify -Dit.test=RegistryRegulationCommandLineRunnerTest -DfailIfNoTests=false

# Coverage HTML report (after `verify`)
open target/site/jacoco/index.html
```

`src/it/java` is wired into the build by `build-helper-maven-plugin`; no manual Maven source
registration is needed.

## Run Locally

```shell
# Build the JAR
mvn clean package

# Run with validate command
java -jar target/registry-regulations-validator-cli.jar validate \
  --bpmn-files=/path/to/bpmn \
  --form-files=/path/to/forms

# Run plan command
java -jar target/registry-regulations-validator-cli.jar plan update-bp-grouping \
  --file=/path/to/bp-grouping

# Run save command
java -jar target/registry-regulations-validator-cli.jar save update-bp-grouping \
  --file-detailed=/path/to/bp-grouping
```

## Architecture

Single Spring Boot CLI application with the following structure:

```
com.epam.digital.data.platform.registry.regulation.validation.cli
├── command/          # CLI commands (help, plan, save, validate)
├── validator/        # Validation rules and logic
├── service/          # Business logic for validation and persistence
├── config/           # Spring configuration and property binding
├── exception/        # Domain exceptions
├── model/            # Data transfer objects
├── support/          # Helper utilities (OpenShift clients, file handling)
└── utils/            # General utilities
```

### Command Layer

- Commands extend Spring Shell's `Command` interface or are annotated with `@ShellCommand`/`@ShellMethod`.
- Located in `com.epam.digital.data.platform.registry.regulation.validation.cli.command.impl`.
- Three main commands: `HelpCommand`, `PlanCommand`, `SaveCommand`, `ValidateCommand`.
- Each command maps to a CLI operation with specific options and arguments.

### Validation Layer

- `Validator` interface defines contract for all validators.
- `ValidationContext` holds shared state during validation (file paths, errors, warnings).
- `ValidationError` captures each validation issue with location and severity.
- Specific validators: `BpmnValidator`, `DmnValidator`, `LiquibaseValidator`, `FormValidator`, etc.
- Validators are chained and executed sequentially per file type.

### Service Layer

- `ValidationService` orchestrates all validation rules.
- `OpenShiftService` communicates with OpenShift API for secret state management.
- `FileService` handles file I/O and path resolution.
- Constructor injection only — use `@RequiredArgsConstructor`.

### Configuration

- `application.yaml` — base config, all profiles inherit.
- `application-local.yaml` — local dev overrides.
- Property binding via `@ConfigurationProperties` + `@Getter/@Setter`.
- OpenShift namespace injected via environment variable `OPENSHIFT_NAMESPACE`.

## Code Conventions

### General

- **Java 21**, **Spring Boot 4.1.x**. Follow Google Java Style Guide, 120-char line limit, 2-space
  indent.
- **Never** use fully qualified class names in code (e.g. `java.util.List`). Always add an import
  and use the short name.
- **Constructor injection only** — never `@Autowired` on fields. `@RequiredArgsConstructor` covers
  most cases.
- Use `lombok.val` for local variables where the type is obvious from the right-hand side.
- Use text blocks (`"""..."""`) in JavaDoc and annotations.

### Lombok

Use `@Slf4j`, `@RequiredArgsConstructor`, `@Getter`, `@Setter`, `@Builder`, `@Data` as
appropriate. Check `lombok.config` at the project root before adding new Lombok features.

### Commands

- Implement Spring Shell `Command` interface or use `@ShellCommand`/`@ShellMethod` annotations.
- Annotate with `@Slf4j`, `@Component`, `@RequiredArgsConstructor`.
- Provide clear help text via `@ShellMethodAvailability` and `@ShellOption` descriptions.
- Validate input parameters early; throw `IllegalArgumentException` for invalid args.
- Return exit codes: `0` (success), `1` (system error), `10` (validation failure).

### Validators

- Implement `Validator` interface: `ValidationResult validate(ValidationContext context)`.
- Add `@Component` + `@Slf4j` + `@RequiredArgsConstructor`.
- Use `@ConditionalOnProperty` to gate validators by feature flag if needed.
- Throw `ValidationException` for unrecoverable errors; collect `ValidationError` for rule violations.
- Logging levels: `log.debug` for detailed checks, `log.info` for major rule violations, `log.error`
  for exceptions.

### Services

- Annotate with `@Service`, `@Slf4j`, `@RequiredArgsConstructor`.
- Gate on a property where needed: `@ConditionalOnProperty`.
- Use clear, descriptive method names: `validateAllFiles()`, `saveToOpenShift()`, etc.
- Throw domain exceptions (`ValidationException`, `PersistenceException`, etc.).
- No `@ExceptionHandler` — let the CLI framework handle error formatting.

### Configuration Classes

- Use `@Configuration` + `@ConfigurationProperties(prefix = "...")` for property binding.
- Add `@Getter` + `@Setter` (Lombok) on `@ConfigurationProperties` beans.
- **Never hardcode default values** for environment-specific properties (URLs, credentials,
  namespaces). Leave fields `null` or require environment variables.
- Exception: `application-local.yaml` and `application-test.yaml` may have localhost defaults.
- Code-level algorithm constants and timeouts are acceptable defaults.

### Javadoc

- Use `/** */` for classes, interfaces, public/package-private methods, and non-obvious fields.
- Use `//` only for short inline clarifications inside method bodies.
- Use `{@link}`, `{@code}`, `<p>`, `<pre>` tags where helpful.
- Document parameter validation: `@param filePath must not be null or empty`.
- Document thrown exceptions: `@throws ValidationException if validation fails`.

## Environment & Configuration Rules

- `application.yaml` — base config, all profiles inherit. No environment-specific fallback values.
- `application-local.yaml` — local dev overrides; localhost values acceptable here.
- Secrets (OpenShift token, registry credentials) arrive via environment variables — never commit
  them.
- OpenShift namespace is injected via `OPENSHIFT_NAMESPACE` environment variable.

## Testing Conventions

### Unit Tests (`src/test/java/`, `*Test.java`)

- Use `@ExtendWith(MockitoExtension.class)` — no Spring context.
- Declare mocks with `@Mock`; instantiate the class under test manually in `@BeforeEach`.
- Use `lenient()` for stubs that not all tests need.
- Use `@DisplayName` on every `@Test` method with a human-readable description.
- Structure test bodies with `// given / // when / // then` comments.
- Use `ArgumentCaptor` to verify complex object arguments passed to mocks.
- For validators: test valid and invalid input scenarios independently.

### Integration Tests (`src/it/java/`, `*IT.java`)

- Annotate with `@SpringBootTest(classes = RegistryRegulationCliApplication.class)`,
  `@ActiveProfiles("local")`.
- Use `@MockitoBean` for external dependencies (OpenShift client, file system mocks).
- Inject test fixtures via Spring or construct manually in `@BeforeEach`.
- Use `@DynamicPropertySource` to inject test-time properties (e.g. `openshift.namespace`).
- No `src/it/resources/` — test infra config comes from `application-local.yaml`.

### Test Data & Fixtures

- Use realistic BPMN, DMN, Liquibase, and form file samples in `src/test/resources/`.
- Create a `TestDataBuilder` or factory for generating test validation contexts.
- Mock `OpenShiftService` for file state tests; use real file I/O for path resolution tests.

## Coverage Gate

JaCoCo enforces **80% line coverage per package** in the `verify` phase (unit + IT exec files
merged). The following are excluded from the gate **and** from Sonar:

- `RegistryRegulationCliApplication.java`
- `**/dto/**`
- `**/config/**`
- `**/exception/**`
- `**/model/**`

**Do not put business logic into these packages** — it will silently bypass coverage enforcement.

## File Validation Rules

Refer to `src/main/java/com/epam/digital/data/platform/registry/regulation/validation/cli/validator/`
for the complete set of validators. Key categories:

- **BPMN** — Process definitions, task configurations, timers, event handlers.
- **DMN** — Decision tables, rule logic.
- **Liquibase** — Database changesets, migration syntax.
- **Forms** — UI form schema, field validators.
- **BP Grouping** — Business process hierarchy and categorization.
- **Authorization** — Role-based access control rules.
- **Templates** — Email, Diia, and Inbox notification templates.

Each validator logs validation errors and returns a `ValidationResult` with the count of
errors/warnings.
