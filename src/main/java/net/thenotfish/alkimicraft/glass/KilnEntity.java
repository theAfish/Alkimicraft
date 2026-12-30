package net.thenotfish.alkimicraft.glass;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;

import java.util.Locale;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;
import static net.thenotfish.alkimicraft.glass.KilnStructure.Form;

/** A single crucible and a fuel shelf. Only a burning/cooling kiln needs scheduled ticks. */
public final class KilnEntity extends BlockEntity {
    private static final int INTERVAL = 10;
    private static final int WORKING = 1040;
    private final DefaultedList<ItemStack> slots = DefaultedList.ofSize(2, ItemStack.EMPTY);
    private static final int LOAD = 0, FUEL = 1;
    private int remaining, heat, progress;

    KilnEntity(BlockPos pos, BlockState state) { super(KILN_ENTITY, pos, state); }

    private enum Job {
        CHAR(420, 14, Items.CHARCOAL), PIPE(800, 10, CLAY_BLOWPIPE),
        IRON(860, 5, HOT_IRON), MELT(1180, 10, GLASS_BATCH), BEND(920, 14, RETORT.asItem());
        final int temperature, duration;
        final Item result;
        Job(int temperature, int duration, Item result) {
            this.temperature = temperature;
            this.duration = duration;
            this.result = result;
        }

        static Job of(ItemStack stack) {
            if (stack.isOf(GLASS_BATCH)) return MELT;
            if (stack.isOf(ROUND_FLASK.asItem())) return BEND;
            if (stack.isOf(UNFIRED_BLOWPIPE)) return PIPE;
            if (stack.isOf(Items.IRON_INGOT) || stack.isOf(HOT_IRON)) return IRON;
            if (stack.isIn(ItemTags.LOGS)) return CHAR;
            return null;
        }
    }

    private static int fuel(ItemStack stack) {
        if (stack.isOf(Items.COAL) || stack.isOf(Items.CHARCOAL)) return 180;
        if (stack.isIn(ItemTags.PLANKS) || stack.isOf(ItemInit.PACKED_STICKS)) return 64;
        return 0;
    }

    private static boolean igniter(ItemStack stack) {
        return stack.isOf(ItemInit.FIRE_PLOUGH) || stack.isOf(Items.FLINT_AND_STEEL);
    }

    static boolean accepts(ItemStack stack) {
        return fuel(stack) > 0 || igniter(stack) || Job.of(stack) != null || stack.getItem() instanceof Blowpipe;
    }

    private boolean ready(Job job) { return job != null && progress >= job.duration; }
    private boolean molten() {
        return heat >= WORKING && slots.get(LOAD).isOf(GLASS_BATCH) && ready(Job.MELT);
    }

    private void publish(ServerWorld world) {
        markDirty();
        int stage = molten() ? 4 : heat >= 780 ? 3 : remaining > 0 || heat >= 250 ? 2 :
                slots.get(LOAD).isEmpty() && slots.get(FUEL).isEmpty() ? 0 : 1;
        var state = getCachedState();
        if (state.get(GlassKiln.STAGE) != stage)
            world.setBlockState(pos, state.with(GlassKiln.STAGE, stage), Block.NOTIFY_LISTENERS);
        if (remaining > 0 || heat > 0) world.scheduleBlockTick(pos, GLASS_KILN, INTERVAL);
    }

    private void feed() {
        var stock = slots.get(FUEL);
        if (!stock.isEmpty()) {
            remaining = fuel(stock);
            stock.decrement(1);
        }
    }

    void fire(ServerWorld world) {
        var front = getCachedState().get(HORIZONTAL_FACING);
        var centre = pos.offset(front.getOpposite());
        Form kiln = KilnStructure.inspect(world, pos, front);
        boolean high = kiln == Form.VAULTED;
        if (remaining > 0 && heat == 0 && !kiln.usable()) {
            world.scheduleBlockTick(pos, GLASS_KILN, 40);
            return;
        }
        if (remaining > 0 && kiln.usable()) {
            var wind = AshWind.forecast(world.getTime());
            double intake = Math.max(0, -wind.x() * front.getOffsetX() - wind.z() * front.getOffsetZ());
            int draft = (int) (18 * intake * AshWind.strength(world, pos.offset(front), wind));
            heat = Math.min(high ? 1260 : 950, heat + 26 + draft);
            if (--remaining == 0) feed();
            if (remaining % 3 == 0) world.spawnParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    centre.getX() + .5, centre.getY() + (high ? 2.04 : 1.05), centre.getZ() + .5,
                    1, .025, .02, .025, .006);
        } else {
            // Broken masonry cuts off draught. The remaining fuel waits for repairs.
            heat = Math.max(0, heat - (kiln.usable() ? (KilnStructure.insulated(world, centre) ? 8 : 16) : 48));
        }
        Job job = Job.of(slots.get(LOAD));
        if (job != null && !ready(job) && kiln.usable() && heat >= job.temperature
                && (job != Job.MELT || high)) {
            if (++progress == job.duration) {
                if (job == Job.CHAR || job == Job.PIPE || job == Job.BEND) {
                    slots.set(LOAD, job.result.getDefaultStack());
                    progress = 0;
                }
                world.playSound(null, pos, SoundEvents.BLOCK_LAVA_POP, SoundCategory.BLOCKS, .75f, 1.35f);
            }
        }
        publish(world);
    }

    void inspect(ServerWorld world, PlayerEntity player) {
        var form = KilnStructure.inspect(world, pos, getCachedState().get(HORIZONTAL_FACING));
        var load = slots.get(LOAD);
        var job = Job.of(load);
        var contents = load.isEmpty() ? Text.translatable("glass.empty") : product(world).getName();
        int seconds = (remaining + fuel(slots.get(FUEL)) * slots.get(FUEL).getCount() + 1) / 2;
        player.sendMessage(Text.translatable("glass.reading",
                Text.translatable("glass.form." + form.name().toLowerCase(Locale.ROOT)), heat + 20,
                seconds, contents, job == null ? (load.isEmpty() ? 0 : 100) : progress * 100 / job.duration), true);
    }

    private ItemStack product(ServerWorld world) {
        var stack = slots.get(LOAD);
        if (Job.of(stack) == Job.IRON)
            return heat >= Job.IRON.temperature && ready(Job.IRON) ? hotIron(world) : Items.IRON_INGOT.getDefaultStack();
        return stack;
    }

    void unload(ServerWorld world, PlayerEntity player) {
        if (!slots.get(LOAD).isEmpty()) {
            var result = product(world);
            slots.set(LOAD, ItemStack.EMPTY);
            progress = 0;
            player.getInventory().offerOrDrop(result);
        } else if (!slots.get(FUEL).isEmpty()) {
            player.getInventory().offerOrDrop(slots.set(FUEL, ItemStack.EMPTY));
        } else return;
        publish(world);
        world.playSound(null, pos, SoundEvents.BLOCK_DECORATED_POT_INSERT, SoundCategory.BLOCKS, .6f, .85f);
    }

    void use(ServerWorld world, ItemStack stack, PlayerEntity player, Hand hand) {
        var front = getCachedState().get(HORIZONTAL_FACING);
        var form = KilnStructure.inspect(world, pos, front);
        var sound = SoundEvents.BLOCK_GRAVEL_PLACE;
        if (fuel(stack) > 0) {
            var stock = slots.get(FUEL);
            if (stock.isEmpty()) slots.set(FUEL, stack.copyWithCount(1));
            else if (ItemStack.areItemsAndComponentsEqual(stock, stack) && stock.getCount() < 4) stock.increment(1);
            else return;
            stack.decrementUnlessCreative(1, player);
        } else if (igniter(stack)) {
            if (remaining > 0 || !form.usable() || slots.get(FUEL).isEmpty()) return;
            feed();
            if (stack.isOf(Items.FLINT_AND_STEEL)) stack.damage(1, player, LivingEntity.getSlotForHand(hand));
            else stack.decrementUnlessCreative(1, player);
            sound = SoundEvents.ITEM_FLINTANDSTEEL_USE;
        } else if (stack.getItem() instanceof Blowpipe) {
            if (form != Form.VAULTED || heat < WORKING) return;
            int stage = Blowpipe.stage(stack);
            if (stage == 0) {
                if (!molten()) return;
                slots.set(LOAD, ItemStack.EMPTY);
                progress = 0;
            }
            Blowpipe.setStage(stack, world, Math.max(stage, 1));
            sound = SoundEvents.BLOCK_LAVA_POP;
        } else if (Job.of(stack) != null && slots.get(LOAD).isEmpty()) {
            slots.set(LOAD, stack.copyWithCount(1));
            progress = 0;
            stack.decrementUnlessCreative(1, player);
            sound = SoundEvents.BLOCK_DECORATED_POT_INSERT;
        } else return;
        publish(world);
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, .65f, .9f);
    }

    void spill(ServerWorld world) {
        slots.set(LOAD, product(world));
        ItemScatterer.spawn(world, pos, slots);
    }

    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        slots.clear();
        Inventories.readNbt(nbt, slots, lookup);
        heat = MathHelper.clamp(nbt.getInt("Heat"), 0, 1260);
        remaining = MathHelper.clamp(nbt.getInt("Burn"), 0, 180);
        Job job = Job.of(slots.get(LOAD));
        progress = job == null ? 0 : MathHelper.clamp(nbt.getInt("Firing"), 0, job.duration);
    }

    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        Inventories.writeNbt(nbt, slots, lookup);
        nbt.putInt("Heat", heat);
        nbt.putInt("Burn", remaining);
        nbt.putInt("Firing", progress);
    }
}
