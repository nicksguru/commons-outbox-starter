package guru.nicks.commons.outbox.listener;

import guru.nicks.commons.outbox.domain.TransactionOutboxProperties;
import guru.nicks.commons.outbox.domain.TransactionOutboxTaskBlockedEvent;

import com.gruelbox.transactionoutbox.TransactionOutbox;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Listens to {@link TransactionOutboxTaskBlockedEvent} and unblocks the task if
 * {@link TransactionOutboxProperties#isUnblockBlockedTasks()} is {@code true}.
 * <p>
 * WARNING: with {@code transaction-outbox.unblock-blocked-tasks=true}, a permanently failing task retries forever - the
 * {@code ERROR}-level log lines written by this listener are the intended alerting hook: configure your log-based
 * alerting to fire on them.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionOutboxTaskBlockedListener implements ApplicationListener<TransactionOutboxTaskBlockedEvent> {

    // DI
    private final TransactionOutboxProperties properties;
    private final TransactionOutbox transactionOutbox;

    @Transactional
    @Override
    public void onApplicationEvent(TransactionOutboxTaskBlockedEvent event) {
        if (!properties.isUnblockBlockedTasks()) {
            return;
        }

        // ERROR level on purpose (see the class Javadoc): a permanently failing task would otherwise retry forever
        // and stay invisible
        log.error("OUTBOX TASK BLOCKED: task '{}' exceeded the max number of failed attempts; unblocking it to resume "
                        + "retries (set 'transaction-outbox.unblock-blocked-tasks=false' to stop infinite retries)",
                event.getTask().getId());

        boolean unblocked = transactionOutbox.unblock(event.getTask().getId());

        if (!unblocked) {
            log.error("OUTBOX TASK BLOCKED: failed to unblock task '{}' (it may have vanished or been concurrently "
                    + "re-processed)", event.getTask().getId());
        }
    }

}
