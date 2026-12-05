# TransactionOutboxTaskBlockedListener

`guru.nicks.commons.outbox.listener.TransactionOutboxTaskBlockedListener` — module `outbox-starter`.

Spring component that listens for [TransactionOutboxTaskBlockedEvent](../domain/TransactionOutboxTaskBlockedEvent.md) and unblocks the blocked task when `transaction-outbox.unblockBlockedTasks=true`. With the flag off (default) it does nothing — blocked tasks then stay blocked until manual intervention.

## Overview

- Implements `ApplicationListener<TransactionOutboxTaskBlockedEvent>`; registered automatically as a `@Component` by classpath scanning — no configuration needed.
- Injects `TransactionOutboxProperties` and the `TransactionOutbox` bean.
- `onApplicationEvent(...)` is `@Transactional` and:
    - returns early when `properties.isUnblockBlockedTasks()` is `false`;
    - otherwise logs a `WARN` and calls `transactionOutbox.unblock(event.getTask().getId())`, resetting the attempt counter so the background job retries the task after the next `per-task-retry-delay`.

## Quick Start

Enable unblocking in configuration — the listener is already on the classpath:

```yaml
transaction-outbox:
  unblock-blocked-tasks: true
  block-after-attempts: 5
  per-task-retry-delay: 10m
```

## Examples

### Alternative: custom listener instead of auto-unblock

Keep unblocking off and react to blocks yourself by defining another listener bean (both listeners receive the event):

```java
import guru.nicks.commons.outbox.domain.TransactionOutboxTaskBlockedEvent;

import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterListener implements ApplicationListener<TransactionOutboxTaskBlockedEvent> {

    @Override
    public void onApplicationEvent(TransactionOutboxTaskBlockedEvent event) {
        // transaction-outbox.unblockBlockedTasks=false:
        // move task.getId() / event.getTask().getInvocation() to a dead-letter store
    }
}
```

## Notes

- `unblockBlockedTasks=true` means retries never give up — combined with a low `block-after-attempts` this can create a permanent retry loop for tasks that can never succeed (e.g. referring to beans that do not exist in this app; see [TransactionOutboxBackgroundJob](../TransactionOutboxBackgroundJob.md)).
- Unblocking is transactional; failures inside the listener roll it back and the task remains blocked.
- The event is consumed synchronously during the outbox flush.

## See Also

- [TransactionOutboxTaskBlockedEvent](../domain/TransactionOutboxTaskBlockedEvent.md) — the event being listened to
- [TransactionOutboxProperties](../domain/TransactionOutboxProperties.md) — the `unblockBlockedTasks` flag
- [CommonsOutboxAutoConfiguration](../config/CommonsOutboxAutoConfiguration.md) — publishes the event
- [Module README](../../../../../../README.md)
- Cucumber tests: [TransactionOutboxTaskUnblockerListener.feature](../../../../../../src/test/resources/cucumber/TransactionOutboxTaskUnblockerListener.feature)
