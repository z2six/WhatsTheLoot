package net.z2six.whatstheloot;

import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.apache.commons.lang3.tuple.Pair;

public final class WtlServerConfig {
    public static final int ABSOLUTE_MAX_SIMULATIONS_PER_REQUEST = 25_000;
    public static final ModConfigSpec SPEC;
    private static final Values SERVER;

    static {
        Pair<Values, ModConfigSpec> specPair = new ModConfigSpec.Builder().configure(Values::new);
        SERVER = specPair.getLeft();
        SPEC = specPair.getRight();
    }

    private WtlServerConfig() {
    }

    public static int maxSimulationsPerRequest() {
        return SERVER.maxSimulationsPerRequest.get();
    }

    public static long maxSimulationsPerUserPerHour() {
        return SERVER.maxSimulationsPerUserPerHour.get();
    }

    public static long globalMaxSimulationsPerHour() {
        return SERVER.globalMaxSimulationsPerHour.get();
    }

    public static void onLoad(ModConfigEvent.Loading event) {
    }

    public static void onReload(ModConfigEvent.Reloading event) {
    }

    private static final class Values {
        private final ModConfigSpec.IntValue maxSimulationsPerRequest;
        private final ModConfigSpec.LongValue maxSimulationsPerUserPerHour;
        private final ModConfigSpec.LongValue globalMaxSimulationsPerHour;

        private Values(ModConfigSpec.Builder builder) {
            builder.comment("WhatsTheLoot server-side request limits. All hourly limits are rolling real-time one-hour windows.")
                    .push("limits");

            this.maxSimulationsPerRequest = builder
                    .comment("Maximum number of loot simulations a player may request in a single /wtl req command.",
                            "This value is hard-capped by the mod at " + ABSOLUTE_MAX_SIMULATIONS_PER_REQUEST + " to avoid extreme requests.")
                    .defineInRange("maxSimulationsPerRequest", 10000, 1, ABSOLUTE_MAX_SIMULATIONS_PER_REQUEST);

            this.maxSimulationsPerUserPerHour = builder
                    .comment("Maximum number of loot simulations a single player may consume within a rolling one-hour window.")
                    .defineInRange("maxSimulationsPerUserPerHour", 50000L, 1L, Long.MAX_VALUE);

            this.globalMaxSimulationsPerHour = builder
                    .comment("Maximum number of loot simulations all players together may consume within a rolling one-hour window.")
                    .defineInRange("globalMaxSimulationsPerHour", 500000L, 1L, Long.MAX_VALUE);

            builder.pop();
        }
    }
}
