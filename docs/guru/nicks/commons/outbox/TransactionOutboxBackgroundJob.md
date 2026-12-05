# TransactionOutboxBackgroundJob

`guru.nicks.commons.outbox.TransactionOutboxBackgroundJob` — module `outbox-starter`.

Scheduled component that retries pending `TransactionOutbox` tasks. It is registered automatically as a `@Component` — usually you never touch the class itself, you tune it via the `transaction-outbox.*` properties.

## Overview

- `retryFailedTasks()` runs on a fixed delay: `@Scheduled(initialDelayString = "${transaction-outbox.backgroundJobInitialDelay}", fixedDelayString = "${transaction-outbox.backgroundJobRestartDelay}")`.
- Each run loops `while (outbox.flush())` — repeatedly flushing until nothing more can be processed in this run — and picks up all tasks whose `per-task-retry-delay` has expired.
- The job is the same in every app that uses the outbox: all instances process ALL tasks in parallel without race conditions (tasks are locked with `SELECT FOR UPDATE SKIP LOCKED` in modern SQL engines, `SELECT FOR UPDATE` in older ones) — increased throughput for free.
- Internal flush errors (not errors inside outboxed tasks) are logged at `ERROR` level with the next restart delay; outboxed-task errors are logged by the library itself via Slf4J.

## Quick Start

Nothing to write — with [CommonsOutboxAutoConfiguration](config/CommonsOutboxAutoConfiguration.md) active and the properties set, the job starts on schedule:

```yaml
transaction-outbox:
  background-job-initial-delay: 30s
  background-job-restart-delay: 1m
  per-task-retry-delay: 2m
```

The startup log prints the resolved delays, e.g. `TransactionOutbox background jobs will start in 30 seconds and restart (no matter how long the job takes) every 1 minute`.

## Examples

### Multi-app deployments

Every app instance flushes every task it finds. Tasks refer to Spring beans by name, so an app without the target bean keeps failing the task and inflating its attempt counter:

- size `block-after-attempts` so that tasks pending for *other* apps are not blocked prematurely;
- never deploy two different apps with same-named beans having same-signature methods that do different things — whichever app picks up a task wins, and strange things may happen.

### Observing progress

Successful tasks are logged at `INFO` by the listener configured in [CommonsOutboxAutoConfiguration](config/CommonsOutboxAutoConfiguration.md); blocked ones fire a [TransactionOutboxTaskBlockedEvent](domain/TransactionOutboxTaskBlockedEvent.md) (see [TransactionOutboxTaskBlockedListener](listener/TransactionOutboxTaskBlockedListener.md)).

## Notes

- `fixedDelayString` semantics: the next invocation is scheduled `backgroundJobRestartDelay` after the previous run *finishes*, however long it took.
- Individual task errors are logged by `TransactionOutboxImpl` through Slf4J — the job cannot log them more precisely.
- The job is a plain `@Component`, so it exists once per Spring context; exclude it or replace the `TransactionOutbox` bean if you flush manually on your own schedule.

## See Also

- [CommonsOutboxAutoConfiguration](config/CommonsOutboxAutoConfiguration.md) — the outbox bean this job flushes
- [OutboxActions](OutboxActions.md) — scheduling the tasks this job retries
- [TransactionOutboxProperties](domain/TransactionOutboxProperties.md) — delay / attempt configuration
- [Module README](../../../../../README.md)
- Cucumber tests: [TransactionOutboxBackgroundJob.feature](../../../../../src/test/resources/cucumber/TransactionOutboxBackgroundJob.feature)
