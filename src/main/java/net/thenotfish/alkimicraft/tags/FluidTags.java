package net.thenotfish.alkimicraft.tags;

import net.minecraft.fluid.Fluid;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

public class FluidTags {
    public static final TagKey<Fluid> SEWAGE = TagKey.of(RegistryKeys.FLUID, Identifier.of("alkimicraft", "sewage"));
}
