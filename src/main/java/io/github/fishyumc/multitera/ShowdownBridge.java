package io.github.fishyumc.multitera;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.battles.runner.graal.GraalShowdownService;
import kotlin.Unit;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.Source;
import org.graalvm.polyglot.Value;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Talks to the Showdown simulator that Cobblemon runs inside GraalJS.
 * The simulator only exists on the logical server, so this works without the mod on clients.
 */
public final class ShowdownBridge {
    private static final String PATCH_FILE = "/multitera/showdown_patch.js";
    private static String patchSource;
    private static boolean warnedNoGraal = false;

    private ShowdownBridge() {
    }

    /** Applies the simulator patch (only once per JS context) and pushes the current config. */
    public static void install() {
        run(context -> {
            Value result = context.eval(Source.create("js", patchSource()));
            pushConfig(context);
            String state = result != null && result.isString() ? result.asString() : String.valueOf(result);
            if ("patched".equals(state)) {
                MultiTera.LOGGER.info("Battle rules patched: {} Terastallization(s) per battle", describeLimit());
            } else if (!"already-patched".equals(state)) {
                MultiTera.LOGGER.warn("Unexpected answer from the battle simulator: {}", state);
            }
        });
    }

    public static void pushConfig() {
        run(ShowdownBridge::pushConfig);
    }

    public static void addPlayer(UUID uuid) {
        run(context -> {
            Value fn = context.getBindings("js").getMember("__multiTeraAddPlayer");
            if (fn != null && fn.canExecute()) {
                fn.execute(uuid.toString());
            }
        });
    }

    private static void pushConfig(Context context) {
        Value fn = context.getBindings("js").getMember("__multiTeraSetConfig");
        if (fn != null && fn.canExecute()) {
            fn.execute(MultiTeraConfig.get().toShowdownJson());
        }
    }

    static String describeLimit() {
        int max = MultiTeraConfig.get().maxTerastallizationsPerBattle;
        return max <= 0 ? "unlimited" : Integer.toString(max);
    }

    private static void run(Consumer<Context> action) {
        Cobblemon.INSTANCE.getShowdownThread().queue(service -> {
            if (service instanceof GraalShowdownService graal) {
                try {
                    action.accept(graal.context);
                } catch (Exception e) {
                    MultiTera.LOGGER.error("Showdown call failed", e);
                }
            } else if (!warnedNoGraal) {
                warnedNoGraal = true;
                MultiTera.LOGGER.warn("Cobblemon is not using the built-in Showdown service ({}); MultiTera cannot change battles",
                        service == null ? "none" : service.getClass().getName());
            }
            return Unit.INSTANCE;
        });
    }

    private static String patchSource() {
        if (patchSource == null) {
            try (InputStream in = ShowdownBridge.class.getResourceAsStream(PATCH_FILE)) {
                if (in == null) {
                    throw new IllegalStateException("Missing " + PATCH_FILE);
                }
                patchSource = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                throw new IllegalStateException("Could not read " + PATCH_FILE, e);
            }
        }
        return patchSource;
    }
}
