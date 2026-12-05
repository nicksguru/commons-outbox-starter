# TransactionOutboxProperties

`guru.nicks.commons.outbox.domain.TransactionOutboxProperties` — module `outbox-starter`.

Immutable configuration properties for the outbox pattern, bound from the `transaction-outbox.*` prefix and consumed by [CommonsOutboxAutoConfiguration](../config/CommonsOutboxAutoConfiguration.md) and [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md). Configure it in `application.yml` — no code needed.

## Overview

- Bound via `@ConfigurationProperties(prefix = "transaction-outbox")` with `@Validated` constraints (`@NotBlank` dialect, `@Min(1)` / `@NotNull` attempt count, `@NotNull` durations).
- Properties:
    - `dialect` (`String`, required) — SQL dialect, one of `MY_SQL_5`, `MY_SQL_8`, `POSTGRESQL_9`, `H2`, `ORACLE`, `MS_SQL_SERVER` (the library's `Dialect` is not an enum).
    - `useJackson` (`boolean`) — flexible object serialization for proxied method arguments (any argument types, polymorphism).
    - `unblockBlockedTasks` (`boolean`) — when `true`, [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md) unblocks tasks blocked after too many failures, so retries last forever.
    - `blockAfterAttempts` (`Integer`, min 1) — max. number of attempts per task.
    - `backgroundJobInitialDelay` (`Duration`, required) — delay before the first background job invocation.
    - `backgroundJobRestartDelay` (`Duration`, required) — fixed delay between background job invocations, regardless of how long a run takes.
    - `perTaskRetryDelay` (`Duration`, required) — per-task interval before the task can be retried; checked by the background job on each run for each task.
- Lombok `@Value` + `@NonFinal` (CGLIB subclass binds values) + `@Builder(toBuilder = true)`.

## Quick Start

```yaml
transaction-outbox:
  dialect: POSTGRESQL_9
  use-jackson: true
  unblock-blocked-tasks: false
  block-after-attempts: 5
  background-job-initial-delay: 30s
  background-job-restart-delay: 1m
  per-task-retry-delay: 2m
```

Durations accept Spring's standard formats: `30s`, `1m`, `2m`, `PT2M`, plain milliseconds (`120000`).

## Examples

### Auto-unblock blocked tasks

To keep retrying blocked tasks forever (the unblocking listener resets the attempt counter via `TransactionOutbox.unblock(...)`):

```yaml
transaction-outbox:
  unblock-blocked-tasks: true
  block-after-attempts: 5
  per-task-retry-delay: 10m
```

With these values a task fails 5 times, is blocked, unblocked immediately, and retries start again after `per-task-retry-delay`.

### Slow background cadence

The restart delay applies after each full run, no matter how long the run took:

```yaml
transaction-outbox:
  background-job-initial-delay: 1m
  background-job-restart-delay: 5m
```

## Notes

- `blockAfterAttempts` works together with `unblockBlockedTasks`: with unblocking off (default), a blocked task stays blocked and an `ERROR` is logged.
- `backgroundJobInitialDelay` / `backgroundJobRestartDelay` are also read directly by the `@Scheduled` annotations of [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md) via `${transaction-outbox.backgroundJobInitialDelay}` / `${transaction-outbox.backgroundJobRestartDelay}`.
- The `dialect` string is converted to the library's `Dialect` by a dedicated `Converter` bean; unknown values throw `IllegalArgumentException` at startup.

## See Also

- [CommonsOutboxAutoConfiguration](../config/CommonsOutboxAutoConfiguration.md) — consumes these properties
- [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md) — scheduling driven by the delay properties
- [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md) — the `unblockBlockedTasks` consumer
- [Module README](../../../../../../README.md)
- Cucumber tests: [TransactionOutboxConfig.feature](../../../../../../src/test/resources/cucumber/TransactionOutboxConfig.feature)
