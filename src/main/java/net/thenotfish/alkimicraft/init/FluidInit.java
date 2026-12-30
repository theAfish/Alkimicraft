package net.thenotfish.alkimicraft.init;

import net.minecraft.fluid.FlowableFluid;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.fluid.FluidToxicSewage;
import net.thenotfish.alkimicraft.fluid.StandingFluid;

public class FluidInit {

    // Fluid
    public static final FlowableFluid TOXIC_SEWAGE_STILL = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "toxic_sewage"), new FluidToxicSewage.Still());
    public static final FlowableFluid TOXIC_SEWAGE_FLOW = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "toxic_sewage_flow"), new FluidToxicSewage.Flowing());
    public static final StandingFluid STANDING_WATER = Registry.register(Registries.FLUID,
            AlkimiCraft.id("standing_water"), new StandingFluid(false));
    public static final StandingFluid STANDING_SEWAGE = Registry.register(Registries.FLUID,
            AlkimiCraft.id("standing_sewage"), new StandingFluid(true));

//    public static final FlowableFluid SALTY_WATER_STILL = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "salty_water"), new FluidSaltyWater.Still());
//    public static final FlowableFluid SALTY_WATER_FLOW = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "salty_water_flow"), new FluidSaltyWater.Flowing());
//
//    public static final FlowableFluid FRESH_WATER_STILL = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "fresh_water"), new FluidFreshWater.Still());
//    public static final FlowableFluid FRESH_WATER_FLOW = Registry.register(Registries.FLUID, Identifier.of(AlkimiCraft.MOD_ID, "fresh_water_flow"), new FluidFreshWater.Flowing());

    public static void init(){

    }
}
