package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;
import net.thenotfish.alkimicraft.blocks.StickRack;
import net.thenotfish.alkimicraft.glass.GlassKiln;
import net.thenotfish.alkimicraft.glass.SmallBottles;
import net.thenotfish.alkimicraft.glass.StoneAnvil;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.minecraft.state.property.Properties.*;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;
import static net.thenotfish.alkimicraft.init.BlockInit.*;

/** Glassworker's court, facing north. The display exists only in a disposable client trial. */
final class GlassPreview {
    static void stock(ServerPlayerEntity player) {
        player.changeGameMode(GameMode.SURVIVAL);
        var bag = player.getInventory();
        bag.clear();
        var items = new ItemConvertible[]{CLAY_BLOWPIPE, IRON_BLOWPIPE, ROUND_FLASK, DEW_FLASK, GLOW_FLASK,
                DISTILLED_FLASK, RETORT, SAND_BATH, EVAPORATING_DISH, Items.CLAY_BALL, ItemInit.REED,
                Items.SAND, UNFIRED_BLOWPIPE};
        for (int i = 0; i < items.length; i++) bag.setStack(i, new ItemStack(items[i]));
    }

    static InventoryScreen inventory(PlayerEntity player) {
        return new InventoryScreen(player) {
            @Override public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
                // Let vanilla draw the actual hovered stack and its translated tooltip.
                var blank = handler.getSlot(12);
                super.render(ctx, x + blank.x + 8, y + blank.y + 8, delta);
            }
        };
    }

    static void smallBottles(ServerPlayerEntity player, BlockPos kiln) {
        var w = player.getServerWorld();
        var shelf = kiln.add(3,0,-1);
        w.removeBlock(shelf.west(),false);
        w.setBlockState(shelf, SMALL_BOTTLES.getDefaultState().with(SmallBottles.SLOTS,15));
    }

    static void laboratory(ServerPlayerEntity player, BlockPos kiln) {
        var w = player.getServerWorld();
        var base = kiln.add(3,0,-1);
        for (int x=2; x<=4; x++) {
            w.removeBlock(kiln.add(x,1,0),false);
            w.setBlockState(kiln.add(x,1,0), WATTLE_WALL.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X));
        }
        w.setBlockState(base,SAND_BATH.getDefaultState().with(LIT,true));
        w.setBlockState(base.east(),ROUND_FLASK.getDefaultState());
        w.setBlockState(base.west(),SAND_BATH.getDefaultState().with(LIT,true));
        var dish = EVAPORATING_DISH.getDefaultState();
        var still = RETORT.getDefaultState().with(HORIZONTAL_FACING,Direction.EAST);
        w.setBlockState(base.west().up(),dish.with((net.minecraft.state.property.IntProperty)
                EVAPORATING_DISH.getStateManager().getProperty("stage"),3));
        w.setBlockState(base.up(),still.with((net.minecraft.state.property.IntProperty)
                RETORT.getStateManager().getProperty("stage"),2));
        w.scheduleBlockTick(base.up(),RETORT,3);
    }

    static BlockPos build(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var kiln = BranchCamp.build(player).north(8).up();
        player.getServer().getOverworld().setTimeOfDay(11650);
        player.getInventory().clear();
        for (int x=-8; x<=8; x++) for (int z=-7; z<=4; z++) {
            var floor = kiln.add(x,-2,z);
            int top = world.getTopY(Heightmap.Type.WORLD_SURFACE,floor.getX(),floor.getZ()) - floor.getY();
            for (int y=top; y>0; y--) world.removeBlock(floor.up(y),false);
            for (int y=top; y<0; y++) world.setBlockState(floor.up(y),ASH_BLOCK.getDefaultState());
            int wear = Math.floorMod(7*x+11*z+3*x*z,13);
            boolean paved = x>=-3 && x<=4 && z>=-2 && z<=2
                    || z == -3 && x>=-2 && x<=3 && wear>3;
            var ground = !paved ? ASH_BLOCK : wear<2 ? Blocks.ANDESITE : wear<5 ? Blocks.TUFF : Blocks.TUFF_BRICKS;
            world.setBlockState(floor,ground.getDefaultState());
        }

        // Firebrick sole and walls enclose one free cell. The rectangular
        // annealer occupies the eastern jamb, with its mouth at bench height.
        var brick = KILN_BRICKS.getDefaultState();
        for (int x=-1; x<=1; x++) for (int z=0; z<=2; z++) {
            var at = kiln.add(x,0,z);
            world.setBlockState(at.down(),brick);
            if (x!=0 || z!=1) world.setBlockState(at,brick);
            if (Math.abs(x)+Math.abs(z-1)==1) world.setBlockState(at.up(),brick);
        }
        world.setBlockState(kiln.south().up(),KILN_CROWN.getDefaultState());
        world.setBlockState(kiln.east(),ANNEALING_CHAMBER.getDefaultState()
                .with(HORIZONTAL_FACING,Direction.NORTH).with(GlassKiln.STAGE,3));
        world.setBlockState(kiln,GLASS_KILN.getDefaultState()
                .with(HORIZONTAL_FACING,Direction.NORTH).with(GlassKiln.STAGE,4));

        // A low wind screen behind the vessels provides a dark background
        // for the glass rims without covering the chimney or facing the fire.
        var bench = BRANCH_DECK.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X).with(DOWN,true);
        var screen = WATTLE_WALL.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X);
        var rail = BRANCH_BEAM.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X);
        var post = BRANCH_POST.getDefaultState();
        var vessels = new Block[]{ROUND_FLASK,DEW_FLASK,GLOW_FLASK};
        for (int x=2; x<=4; x++) {
            var shelf = kiln.add(x,0,-1);
            world.setBlockState(shelf.down(),bench);
            world.setBlockState(shelf,vessels[x-2].getDefaultState());
            world.setBlockState(shelf.south().down(),screen);
            world.setBlockState(shelf.south(),screen);
            world.setBlockState(shelf.south().up(),x==2 ? post : rail);
        }
        for (int y=-1; y<=1; y++) world.setBlockState(kiln.add(5,y,0),post);
        world.setBlockState(kiln.add(5,2,0),WIND_VANE.getDefaultState());
        world.setBlockState(kiln.add(5,-1,-1),WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL,3));
        world.setBlockState(kiln.add(-2,-1,-1),STONE_ANVIL.getDefaultState().with(StoneAnvil.STAGE,2));
        world.setBlockState(kiln.add(-3,-1,0),STICK_RACK.getDefaultState()
                .with(HORIZONTAL_FACING,Direction.NORTH).with(StickRack.STICKS,13));
        world.setBlockState(kiln.add(-2,-1,1),WOODEN_BARREL.getDefaultState());
        world.setBlockState(kiln.add(-3,-1,1),WOODEN_BARREL.getDefaultState());
        for (int i=0; i<7; i++) {
            int x = i<4 ? -4-i%2 : 6;
            int z = i<4 ? i : i-5;
            var grass = kiln.add(x,-1,z);
            if (i%3==0) world.setBlockState(grass,EMBERBUD.getDefaultState().with(AGE_3,3));
            else {
                world.setBlockState(grass.down(),Blocks.SAND.getDefaultState());
                world.setBlockState(grass,PLUMEGRASS.getDefaultState().with(AGE_3,3));
            }
        }
        return kiln;
    }
}
