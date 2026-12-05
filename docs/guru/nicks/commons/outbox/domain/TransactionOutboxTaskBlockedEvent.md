# TransactionOutboxTaskBlockedEvent

`guru.nicks.commons.outbox.domain.TransactionOutboxTaskBlockedEvent` — module `outbox-starter`.

Spring `ApplicationEvent` published when an outboxed task is blocked after too many retry failures. Listen for it to implement custom alerting or (via the built-in listener) automatic unblocking.

## Overview

- Published by the `TransactionOutbox` listener created in [CommonsOutboxAutoConfiguration](../config/CommonsOutboxAutoConfiguration.md) from its `blocked(...)` callback — always, regardless of the `unblockBlockedTasks` property.
- Extends `org.springframework.context.ApplicationEvent`; the source is the library's `TransactionOutboxEntry`.
- Immutable Lombok `@Value` class with `@ToString` / `@EqualsAndHashCode` including the superclass.
- `getTask()` returns `getSource()` cast to `TransactionOutboxEntry` (convenience accessor).

## Quick Start

```java
import guru.nicks.commons.outbox.domain.TransactionOutboxTaskBlockedEvent;

import com.gruelbox.transactionoutbox.TransactionOutboxEntry;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
public class BlockedTaskAlert implements ApplicationListener<TransactionOutboxTaskBlockedEvent> {

    @Override
    public void onApplicationEvent(TransactionOutboxTaskBlockedEvent event) {
        TransactionOutboxEntry task = event.getTask();
        // notify ops: task.getId() exceeded blockAfterAttempts
    }
}
```

## Examples

### Reading task details

The entry exposes the outboxed method and attempt statistics:

```java
import guru.nicks.commons.outbox.domain.TransactionOutboxTaskBlockedEvent;

import com.gruelbox.transactionoutbox.TransactionOutboxEntry;

@Component
public class BlockedTaskMetrics {

    public void onBlocked(TransactionOutboxTaskBlockedEvent event) {
        TransactionOutboxEntry task = event.getTask();
        var invocation = task.getInvocation();       // bean name + method + arguments
        var lastAttempt = task.getLastAttempt();     // timestamp / exception of the last try
        // record metrics or store in a dead-letter table
    }
}
```

### Observing the built-in unblocking flow

The shipped [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md) reacts to this event and calls `TransactionOutbox.unblock(...)` when `transaction-outbox.unblockBlockedTasks=true` — an additional listener of your own can coexist with it.

## Notes

- The event is also published when `unblockBlockedTasks=false` — in that case the block is additionally logged at `ERROR` level and nothing unblocks the task automatically.
- Event listeners run synchronously in the publishing thread (outbox flush); keep them fast or offload to a queue.
- Constructing the event directly is rarely useful; it is meant to be consumed, not produced.

## See Also

- [TransactionOutboxTaskBlockedListener](../listener/TransactionOutboxTaskBlockedListener.md) — built-in consumer that unblocks tasks
- [CommonsOutboxAutoConfiguration](../config/CommonsOutboxAutoConfiguration.md) — publishes the event
- [TransactionOutboxProperties](TransactionOutboxProperties.md) — `blockAfterAttempts` / `unblockBlockedTasks` tuning
- [Module README](../../../../../../README.md)
- Cucumber tests: [TransactionOutboxTaskUnblockerListener.feature](../../../../../../src/test/resources/cucumber/TransactionOutboxTaskUnblockerListener.feature)
