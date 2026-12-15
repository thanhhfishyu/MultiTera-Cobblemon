package io.github.fishyumc.multitera;

import com.cobblemon.mod.common.api.Priority;
import com.cobblemon.mod.common.api.battles.model.PokemonBattle;
import com.cobblemon.mod.common.api.events.CobblemonEvents;
import com.cobblemon.mod.common.api.events.battles.instruction.TerastallizationEvent;
import kotlin.Unit;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Mega Showdown drains the Tera Orb every time a Pokemon Terastallizes. With several Terastallizations per battle
 * the orb would empty after one or two fights, so extra Terastallizations use {@code extraTeraOrbCost} instead.
 */
public final class TeraOrbHandler {
    private static final TagKey<Item> TERA_ORB = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("mega_showdown", "tera_orb"));

    private static final Map<PokemonBattle, Map<UUID, Integer>> USES = new WeakHashMap<>();
    private static final Map<UUID, Snapshot> PENDING = new HashMap<>();
    private static Method findOrb;
    private static boolean lookupDone = false;

    private record Snapshot(ItemStack orb, int damage) {
    }

    private TeraOrbHandler() {
    }

    public static void register() {
        if (!FabricLoader.getInstance().isModLoaded("mega_showdown")) {
            return;
        }
        // Runs before Mega Showdown's own handler (NORMAL priority) ...
        CobblemonEvents.TERASTALLIZATION.subscribe(Priority.HIGHEST, event -> {
            before(event);
            return Unit.INSTANCE;
        });
        // ... and this one after it.
        CobblemonEvents.TERASTALLIZATION.subscribe(Priority.LOWEST, event -> {
            after(event);
            return Unit.INSTANCE;
        });
    }

    private static void before(TerastallizationEvent event) {
        ServerPlayer player = event.getPokemon().getEffectedPokemon().getOwnerPlayer();
        if (player == null) {
            return;
        }
        int count = USES.computeIfAbsent(event.getBattle(), b -> new HashMap<>()).merge(player.getUUID(), 1, Integer::sum);
        MultiTeraConfig config = MultiTeraConfig.get();
        if (!config.enabled || count < 2) {
            return;
        }
        ItemStack orb = findOrb(player);
        if (!orb.isEmpty()) {
            PENDING.put(player.getUUID(), new Snapshot(orb, orb.getDamageValue()));
        }
    }

    private static void after(TerastallizationEvent event) {
        ServerPlayer player = event.getPokemon().getEffectedPokemon().getOwnerPlayer();
        if (player == null) {
            return;
        }
        Snapshot snapshot = PENDING.remove(player.getUUID());
        if (snapshot == null) {
            return;
        }
        ItemStack orb = snapshot.orb();
        // Only touch the orb if Mega Showdown actually charged it (it skips the cost for Terapagos owners).
        if (orb.getDamageValue() > snapshot.damage()) {
            orb.setDamageValue(snapshot.damage() + MultiTeraConfig.get().extraTeraOrbCost);
        }
    }

    private static ItemStack findOrb(ServerPlayer player) {
        if (!lookupDone) {
            lookupDone = true;
            try {
                Class<?> utils = Class.forName("com.github.yajatkaul.mega_showdown.utils.AccessoriesUtils");
                findOrb = utils.getMethod("findFirstItemWithTag", LivingEntity.class, TagKey.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                MultiTera.LOGGER.warn("Could not find Mega Showdown's Tera Orb lookup; extraTeraOrbCost is ignored");
            }
        }
        if (findOrb == null) {
            return ItemStack.EMPTY;
        }
        try {
            Object result = findOrb.invoke(null, player, TERA_ORB);
            return result instanceof ItemStack stack ? stack : ItemStack.EMPTY;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }
}
