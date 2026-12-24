package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;

/** Selection bounds in the same 16-unit space as the sprites. A very narrow
 * sprout has a four-pixel target. Flower stems do not catch clicks above the leaves. */
final class PlantOutlines {
    private PlantOutlines() {}

    static final VoxelShape[] EMBERBUD = {
            shoot(2, 4), shoot(3, 6), shoot(5, 8), crown(6, 7, 3, 11)};
    static final VoxelShape[] PLUMEGRASS = {
            shoot(3, 4), shoot(4, 7), shoot(5, 12), crown(7, 10, 5, 15)};
    static final VoxelShape[] ROSETTE = {
            shoot(4, 3), shoot(5, 5), crown(6, 6, 2, 8), crown(7, 8, 3, 13)};
    static final VoxelShape[] FROSTBELL = {
            shoot(2, 3), shoot(3, 6), shoot(4, 10), crown(6, 10, 3, 15)};
    static final VoxelShape[] GLASSWORT = {
            shoot(4, 5), shoot(4, 8), shoot(6, 11), shoot(7, 14)};
    static final VoxelShape[] RESURRECTION = {
            shoot(4, 5), shoot(7, 6), shoot(7, 10), crown(7, 10, 4, 14)};
    private static final VoxelShape SEED = shoot(4, 1);
    static final VoxelShape[] ARTEMISIA = {
            SEED, shoot(5, 4), shoot(5, 4), shoot(5, 10), shoot(5, 10), shoot(7, 14), shoot(7, 15), shoot(7, 15)};
    static final VoxelShape[] BEANS = {
            SEED, shoot(3, 4), shoot(3, 4), shoot(5, 10), shoot(5, 10), shoot(6, 15), shoot(6, 15), shoot(6, 15)};
    static final VoxelShape[] IRON_ROOT = {
            SEED, shoot(4, 4), shoot(4, 7), shoot(6, 9), shoot(7, 12), shoot(7, 13), shoot(7, 13), shoot(7, 13)};
    static final VoxelShape[] BUCKTHORN = {
            SEED, shoot(3, 4), shoot(4, 10), shoot(7, 15), shoot(7, 15), shoot(7, 15)};

    // Copper leaves lie on four inclined planes. Only the flower rises above them.
    static final VoxelShape[] COPPER = {
            SEED, crown(5, 4, 2, 5), crown(5, 4, 2, 5), crown(5, 4, 2, 5),
            crown(6, 5, 2, 9), crown(6, 5, 2, 9), crown(6, 5, 2, 9), crown(7, 6, 3, 15)};
    static final VoxelShape[] POPLAR = {
            SEED, shoot(3, 4), shoot(3, 4), shoot(4, 9), shoot(4, 9), shoot(6, 16), shoot(6, 16), shoot(6, 16)};
    static final VoxelShape[] LAUREL = {
            SEED, shoot(3, 4), shoot(3, 4), shoot(4, 9), shoot(4, 9), shoot(4, 9), shoot(6, 10), shoot(6, 10)};
    static final VoxelShape LANTERN = crown(5, 10, 3, 14);

    private static VoxelShape shoot(int r, int height) {
        return Block.createCuboidShape(8 - r, 0, 8 - r, 8 + r, height, 8 + r);
    }

    private static VoxelShape crown(int r, int shoulder, int tip, int height) {
        return VoxelShapes.union(shoot(r, shoulder), shoot(tip, height));
    }
}
