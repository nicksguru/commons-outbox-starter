# CommonsOutboxAutoConfiguration

`guru.nicks.commons.outbox.config.CommonsOutboxAutoConfiguration` — module `outbox-starter`.

Auto-configuration for the [transaction-outbox](https://github.com/gruelbox/transaction-outbox) library. It wires the `TransactionOutbox` bean, its `Persistor` and supporting converters — reach for it by simply adding the starter and configuring the `transaction-outbox.*` properties; works with JPA transactions only (MongoDB transactions are not supported).

## Overview

- `TransactionOutbox` bean (only if none exists — `@ConditionalOnMissingBean`), built with:
    - `SpringTransactionManager` — grabs the app `DataSource` bean itself (`@Import`ed).
    - `SpringInstantiator` — resolves outboxed target beans from the Spring context by name, no constructors called (`@Import`ed).
    - retry tuning from [TransactionOutboxProperties](../domain/TransactionOutboxProperties.md): `attemptFrequency(perTaskRetryDelay)`, `blockAfterAttempts(...)`.
    - a listener that logs successful tasks and publishes a [TransactionOutboxTaskBlockedEvent](../domain/TransactionOutboxTaskBlockedEvent.md) when a task is blocked after too many failed attempts.
- `Persistor` bean (only if none exists): `DefaultPersistor` with the SQL dialect from properties (default `POSTGRESQL_9`); when `transaction-outbox.useJackson=true`, arguments are serialized with `JacksonInvocationSerializer` using the app-wide `ObjectMapper`.
- `Converter<String, Dialect>` bean (`outboxDialectConverter`) — converts the dialect property string (`MY_SQL_5`, `MY_SQL_8`, `POSTGRESQL_9`, `H2`, `ORACLE`, `MS_SQL_SERVER`) to the library's `Dialect`; unknown values throw `IllegalArgumentException`.
- Also registers the `TransactionOutboxJacksonModule` in the shared `ObjectMapper` so `Invocation` / `TransactionOutboxEntry` objects can be serialized when sent somewhere.

## Quick Start

Add the starter (see the module README for the Maven setup) and set the properties:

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

Then schedule work through an [OutboxActions](../OutboxActions.md) implementation — the background job ([TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md)) is registered automatically as a `@Component` and flushes due tasks.

## Examples

### What the TransactionOutbox listener does

Behavior is fixed by the auto-configuration; understanding it helps to pick the right properties:

- On success — the task is logged at `INFO` level.
- On being blocked (too many failed retries, `blockAfterAttempts` exceeded):
    - with `unblock-blocked-tasks=false` (default) — the block is logged at `ERROR` level and retries stop until manual intervention;
    - a `TransactionOutboxTaskBlockedEvent` is published either way, consumed by [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md).

### Overriding beans

Define your own `TransactionOutbox` or `Persistor` bean to replace the auto-configured one:

```java
import com.gruelbox.transactionoutbox.Persistor;
import com.gruelbox.transactionoutbox.TransactionOutbox;

@Bean
public Persistor persistor() {
    // wins over the auto-configured DefaultPersistor
    return Persistor.forDialect(Dialect.POSTGRESQL_9);
}
```

## Notes

- JPA transactions only: the library interacts with the `DataSource` through `SpringTransactionManager`; Mongo transactions are not supported.
- The `TransactionOutbox` bean is intentionally the same in every app instance, and so is the background job — see the multi-app caveats in [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md).
- The dialect property is a plain string (the library's `Dialect` is not an enum), which is why the `Converter` bean maps it manually; a typo in the property fails fast at startup.
- Not all properties are logged at startup — they may contain sensitive data; only the dialect is logged at `DEBUG` level.

## See Also

- [TransactionOutboxProperties](../domain/TransactionOutboxProperties.md) — every `transaction-outbox.*` property
- [OutboxActions](../OutboxActions.md) — how to schedule outboxed work
- [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md) — the retry loop
- [TransactionOutboxTaskBlockedEvent](../domain/TransactionOutboxTaskBlockedEvent.md), [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md) — blocked-task handling
- [Module README](../../../../../../README.md)
- Cucumber tests: [TransactionOutboxConfig.feature](../../../../../../src/test/resources/cucumber/TransactionOutboxConfig.feature), [TransactionOutboxPersistor.feature](../../../../../../src/test/resources/cucumber/TransactionOutboxPersistor.feature)
