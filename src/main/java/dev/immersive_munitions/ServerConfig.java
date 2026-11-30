package dev.immersive_munitions;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server config (per world, in the world's serverconfig folder, sent to every player who joins so their Ammunition
 * Assembler belts run in step with the server): machine speed and power.
 */
public final class ServerConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.DoubleValue ASSEMBLER_TIME;
    public static final ForgeConfigSpec.DoubleValue ASSEMBLER_ENERGY;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("The Ammunition Assembler.").translation(Config.KEY + "assembler").push("assembler");
        ASSEMBLER_TIME = builder
                .comment("How long each round takes on the Ammunition Assembler's belt, as a multiple of its recipe's time.",
                        "0.5 is twice as fast, 2 is half as fast.")
                .translation(Config.KEY + "time_multiplier")
                .defineInRange("time_multiplier", 1.0, 0.1, 10.0);
        ASSEMBLER_ENERGY = builder
                .comment("How much energy each round takes, as a multiple of its recipe's energy. 0 makes it free.")
                .translation(Config.KEY + "energy_multiplier")
                .defineInRange("energy_multiplier", 1.0, 0.0, 10.0);
        builder.pop();
        SPEC = builder.build();
    }

    private ServerConfig() {}
}
