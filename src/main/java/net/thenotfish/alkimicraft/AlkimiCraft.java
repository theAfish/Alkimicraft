package net.thenotfish.alkimicraft;

import java.util.Set;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.*;
import static net.minecraft.server.command.CommandManager.literal;

public class AlkimiCraft implements ModInitializer {
    public static final String MOD_ID = "alkimicraft";
    public static final RegistryKey<World> WORLD_KEY = RegistryKey.of(RegistryKeys.WORLD, id("the_dry"));

    public static Identifier id(String path) {
        return Identifier.of(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        FluidInit.init();
        BlockInit.init();
        ItemInit.init();
        net.thenotfish.alkimicraft.items.PlantGuide.init();
        BlockEntityInit.init();
        RecipeInit.init();
        EntityInit.init();
        ScreenInit.init();
        StructureInit.init();
        LootTableInit.init();

        Registry.register(Registries.ITEM_GROUP, id("item_group"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.alkimicraft.item_group"))
                .icon(ItemInit.TIPI_FIRE::getDefaultStack)
                .entries((context, entries) -> Registries.ITEM.stream()
                        .filter(item -> MOD_ID.equals(Registries.ITEM.getId(item).getNamespace()))
                        .filter(item -> !ItemInit.SEEDS.contains(item))
                        .forEach(entries::add)).build());
        Registry.register(Registries.ITEM_GROUP, id("seeds_group"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.alkimicraft.seeds_group"))
                .icon(ItemInit.DESERT_POPLAR_SEEDS::getDefaultStack)
                .entries((context, entries) -> ItemInit.SEEDS.forEach(entries::add)).build());

        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) ->
                dispatcher.register(literal("fabric_dimension_test").requires(source -> source.hasPermissionLevel(2))
                        .executes(context -> {
                            ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
                            ServerWorld target = context.getSource().getServer().getWorld(
                                    player.getWorld().getRegistryKey() == WORLD_KEY ? World.OVERWORLD : WORLD_KEY);
                            return teleport(player, target) ? 1 : 0;
                        })));
    }

    public static boolean teleport(ServerPlayerEntity player, ServerWorld target) {
        if (target == null) return false;
        double y = Math.max(150, target.getTopY(Heightmap.Type.MOTION_BLOCKING,
                player.getBlockX(), player.getBlockZ()) + 2);
        if (!player.teleport(target, player.getX(), y, player.getZ(), Set.of(),
                player.getYaw(), player.getPitch())) return false;
        player.fallDistance = 0;
        player.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 500));
        return true;
    }
}
