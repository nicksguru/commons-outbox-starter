# OutboxActions

`guru.nicks.commons.outbox.OutboxActions` — module `outbox-starter`.

Interface for beans that store actions in the `TransactionOutbox` and let the library perform them later. Implement it in a Spring service when you need "do X after commit" semantics or retryable background work with the arguments persisted in the DB.

## Overview

- `getTransactionOutbox()` — exposes the injected `TransactionOutbox` bean (from [CommonsOutboxAutoConfiguration](config/CommonsOutboxAutoConfiguration.md)).
- `default <T> T createProxyFor(Class<T> targetClass)` — calls `TransactionOutbox.schedule(targetClass)` and returns a proxy; calling a method on the proxy records the invocation in the outbox table and executes it after the current transaction commits.
- Methods invoked through the proxy join the caller's transaction: they run on commit (or are dropped with a rollback). Using the outbox without a parent transaction is also possible — pure retry semantics with failed invocations persisted in the DB.
- Outboxed methods must not be `private` on the implementation (dependency injection does not work for `private` methods in `TransactionOutbox.schedule(Class)` proxies) — the convention here is `protected`.

## Quick Start

```java
import guru.nicks.commons.outbox.OutboxActions;

import com.gruelbox.transactionoutbox.TransactionOutbox;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmailOutboxActions implements OutboxActions {

    @Getter(onMethod_ = @Override)
    private final TransactionOutbox transactionOutbox;

    protected void sendWelcomeEmail(String userId) {
        // called by the outbox: send email via external service
    }
}
```

Schedule the action inside a transactional caller:

```java
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final EmailOutboxActions emailOutboxActions;

    @Transactional
    public void register(String userId) {
        // ...save the user...

        // stored in the outbox table in the SAME transaction; executed after commit
        emailOutboxActions
                .createProxyFor(EmailOutboxActions.class)
                .sendWelcomeEmail(userId);
    }
}
```

## Examples

### Transactional ordering guarantee

The invocation row is inserted in the caller's transaction — if the transaction rolls back, the action is never executed:

```java
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RegistrationService {

    private final EmailOutboxActions emailOutboxActions;

    @Transactional
    public void register(String userId) {
        emailOutboxActions
                .createProxyFor(EmailOutboxActions.class)
                .sendWelcomeEmail(userId);
        // if anything below throws, the outbox row is rolled back too
    }
}
```

### Retrying without a parent transaction

Outboxing also works standalone to retry flaky code: the method name and arguments are stored in the DB and re-executed by the background job until success — subject to the multi-app caveats in [TransactionOutboxBackgroundJob](TransactionOutboxBackgroundJob.md).

```java
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SyncJob {

    private final EmailOutboxActions emailOutboxActions;

    public void enqueueSync(String userId) {
        // no @Transactional here: the action is retried by the background job on failure
        emailOutboxActions
                .createProxyFor(EmailOutboxActions.class)
                .sendWelcomeEmail(userId);
    }
}
```

## Notes

- Keep outboxed methods `protected` (or public) — `private` breaks the proxy.
- All public methods of the implementation must be transactional — Mongo transactions are not supported by the library, JPA only.
- The proxy call itself does nothing except persist the invocation; the actual execution happens either on commit or later by [TransactionOutboxBackgroundJob](TransactionOutboxBackgroundJob.md).
- Retry limits and delays are controlled by [TransactionOutboxProperties](domain/TransactionOutboxProperties.md) (`block-after-attempts`, `per-task-retry-delay`).

## See Also

- [TransactionOutboxBackgroundJob](TransactionOutboxBackgroundJob.md) — retries failed tasks in the background
- [CommonsOutboxAutoConfiguration](config/CommonsOutboxAutoConfiguration.md) — the `TransactionOutbox` bean behind the proxy
- [TransactionOutboxProperties](domain/TransactionOutboxProperties.md) — retry tuning
- [Module README](../../../../../README.md)
- Cucumber tests: [OutboxActions.feature](../../../../../src/test/resources/cucumber/OutboxActions.feature)
