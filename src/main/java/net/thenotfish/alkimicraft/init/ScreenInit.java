package net.thenotfish.alkimicraft.init;

import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.resource.featuretoggle.FeatureFlags;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.screen.MicroscopeScreenHandler;
import net.thenotfish.alkimicraft.screen.WoodenBarrelScreenHandler;

public class ScreenInit {
    public static final ScreenHandlerType<WoodenBarrelScreenHandler> WOODEN_BARREL_SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER, Identifier.of(AlkimiCraft.MOD_ID, "wooden_barrel"), new ScreenHandlerType<>(WoodenBarrelScreenHandler::new, FeatureFlags.VANILLA_FEATURES));
    public static final ScreenHandlerType<MicroscopeScreenHandler> MICROSCOPE_SCREEN_HANDLER = Registry.register(Registries.SCREEN_HANDLER, Identifier.of(AlkimiCraft.MOD_ID, "microscope"), new ScreenHandlerType<>(MicroscopeScreenHandler::new, FeatureFlags.VANILLA_FEATURES));

    public static void init(){
    }
}
