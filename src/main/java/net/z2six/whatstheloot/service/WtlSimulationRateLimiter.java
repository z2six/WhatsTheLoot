package net.z2six.whatstheloot.service;

import java.text.NumberFormat;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.z2six.whatstheloot.WtlServerConfig;

public final class WtlSimulationRateLimiter {
    private static final long WINDOW_MILLIS = 60L * 60L * 1000L;
    private static final NumberFormat NUMBER_FORMAT = NumberFormat.getIntegerInstance(Locale.ROOT);
    private static final Map<UUID, UsageWindow> PER_USER_USAGE = new HashMap<>();
    private static final UsageWindow GLOBAL_USAGE = new UsageWindow();

    private WtlSimulationRateLimiter() {
    }

    public static synchronized ConsumptionResult tryConsume(UUID userId, int simulations) {
        ConsumptionGrant grant = tryConsumeUpTo(userId, simulations);
        if (grant.grantedSimulations() == simulations) {
            return ConsumptionResult.permitted();
        }
        return ConsumptionResult.denied(grant.message());
    }

    public static synchronized ConsumptionGrant tryConsumeUpTo(UUID userId, int simulations) {
        long now = System.currentTimeMillis();
        UsageWindow userUsage = PER_USER_USAGE.computeIfAbsent(userId, ignored -> new UsageWindow());

        userUsage.purgeExpired(now);
        GLOBAL_USAGE.purgeExpired(now);

        long userLimit = WtlServerConfig.maxSimulationsPerUserPerHour();
        long globalLimit = WtlServerConfig.globalMaxSimulationsPerHour();
        long remainingUser = Math.max(0L, userLimit - userUsage.total);
        long remainingGlobal = Math.max(0L, globalLimit - GLOBAL_USAGE.total);
        int granted = (int) Math.min(simulations, Math.min(remainingUser, remainingGlobal));
        if (granted <= 0) {
            if (remainingUser <= remainingGlobal) {
                return ConsumptionGrant.denied(
                        "Your rolling 1-hour limit is " + format(userLimit) + ", and you have "
                                + format(remainingUser) + " simulations remaining.");
            }
            return ConsumptionGrant.denied(
                    "The server-wide rolling 1-hour limit is " + format(globalLimit) + ", and "
                            + format(remainingGlobal) + " simulations remain globally.");
        }

        userUsage.add(now, granted);
        GLOBAL_USAGE.add(now, granted);

        if (granted == simulations) {
            return ConsumptionGrant.full(granted);
        }

        if (remainingUser <= remainingGlobal) {
            return ConsumptionGrant.partial(
                    granted,
                    "Your rolling 1-hour limit only allowed " + format(granted) + " more simulations out of the requested "
                            + format(simulations) + ".");
        }
        return ConsumptionGrant.partial(
                granted,
                "The server-wide rolling 1-hour limit only allowed " + format(granted) + " more simulations out of the requested "
                        + format(simulations) + ".");
    }

    public static synchronized void onServerStarted(ServerStartedEvent event) {
        reset();
    }

    public static synchronized void onServerStopped(ServerStoppedEvent event) {
        reset();
    }

    private static void reset() {
        PER_USER_USAGE.clear();
        GLOBAL_USAGE.clear();
    }

    private static String format(long value) {
        return NUMBER_FORMAT.format(value);
    }

    public record ConsumptionResult(boolean allowed, String message) {
        public static ConsumptionResult permitted() {
            return new ConsumptionResult(true, "");
        }

        public static ConsumptionResult denied(String message) {
            return new ConsumptionResult(false, message);
        }
    }

    public record ConsumptionGrant(int grantedSimulations, String message) {
        public static ConsumptionGrant full(int simulations) {
            return new ConsumptionGrant(simulations, "");
        }

        public static ConsumptionGrant partial(int simulations, String message) {
            return new ConsumptionGrant(simulations, message);
        }

        public static ConsumptionGrant denied(String message) {
            return new ConsumptionGrant(0, message);
        }
    }

    private static final class UsageWindow {
        private final Deque<UsageRecord> records = new ArrayDeque<>();
        private long total;

        private void add(long timestamp, int simulations) {
            this.records.addLast(new UsageRecord(timestamp, simulations));
            this.total += simulations;
        }

        private void purgeExpired(long now) {
            long cutoff = now - WINDOW_MILLIS;
            while (!this.records.isEmpty() && this.records.peekFirst().timestamp < cutoff) {
                UsageRecord record = this.records.removeFirst();
                this.total -= record.simulations;
            }
        }

        private void clear() {
            this.records.clear();
            this.total = 0L;
        }
    }

    private static final class UsageRecord {
        private final long timestamp;
        private final int simulations;

        private UsageRecord(long timestamp, int simulations) {
            this.timestamp = timestamp;
            this.simulations = simulations;
        }
    }
}
