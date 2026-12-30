package net.thenotfish.alkimicraft.glass;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BakedQuadFactory;
import net.minecraft.client.render.model.BasicBakedModel;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.AlkimiCraft;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;

/** Taper the rings defined in art/flask-body.mjs once at resource load.
 *  Each shoulder is a trapezoid, so all four slopes meet the neck without
 *  intersecting translucent boxes. The neck, liquid and kiln are untouched. */
@Environment(EnvType.CLIENT)
final class FlaskModel {
    private static final Identifier BLANK = AlkimiCraft.id("item/blown_bottle");
    private static final Set<Identifier> WALLS = Set.of(BLANK,
            AlkimiCraft.id("block/flask_planes"), AlkimiCraft.id("block/flask_planes_hot"));

    private FlaskModel() {}

    static void init() {
        ModelLoadingPlugin.register(ctx -> ctx.modifyModelAfterBake().register((model, bake) -> {
            var id = bake.resourceId();
            if (id == null && bake.topLevelId() != null) id = bake.topLevelId().id();
            if (id == null || !id.getNamespace().equals(AlkimiCraft.MOD_ID)
                    || !(model instanceof BasicBakedModel basic)) return model;
            return shape(basic);
        }));
    }

    private static BasicBakedModel shape(BasicBakedModel model) {
        var random = Random.create(0);
        var source = model.getQuads(null, null, random);
        float minX=1, minY=2, minZ=1, maxX=0, maxY=-1, maxZ=0;
        for (var quad : source) {
            if (!WALLS.contains(quad.getSprite().getContents().getId())) continue;
            var v = quad.getVertexData();
            for (int i=0; i<v.length; i+=v.length/4) {
                float x=Float.intBitsToFloat(v[i]), y=Float.intBitsToFloat(v[i+1]), z=Float.intBitsToFloat(v[i+2]);
                minX=Math.min(minX,x); maxX=Math.max(maxX,x);
                minY=Math.min(minY,y); maxY=Math.max(maxY,y);
                minZ=Math.min(minZ,z); maxZ=Math.max(maxZ,z);
            }
        }
        // Only the square blanks carry this texture. Also leave any already
        // shaped or differently proportioned resource-pack model alone.
        float h=maxY-minY;
        if (h<=0 || Math.abs(maxX-minX-h)>.001f || Math.abs(maxZ-minZ-h)>.001f) return model;
        float cx=(maxX+minX)/2, cz=(maxZ+minZ)/2;
        var shaped = new ArrayList<BakedQuad>(source.size());
        for (var quad : source) {
            var sprite=quad.getSprite().getContents().getId();
            if (!WALLS.contains(sprite)) {
                shaped.add(quad);
                continue;
            }
            int[] v=quad.getVertexData().clone();
            for (int i=0; i<v.length; i+=v.length/4) {
                float level=(Float.intBitsToFloat(v[i+1])-minY)/h;
                if (sprite.equals(BLANK)) level=1-level;
                // A shallow heel, tall flat walls and a 45-degree shoulder.
                float scale=1-2*Math.max(0,level-.74f)-2*Math.max(0,.085f-level);
                v[i]=Float.floatToRawIntBits(cx+(Float.intBitsToFloat(v[i])-cx)*scale);
                v[i+2]=Float.floatToRawIntBits(cz+(Float.intBitsToFloat(v[i+2])-cz)*scale);
            }
            shaped.add(new BakedQuad(v,quad.getColorIndex(),BakedQuadFactory.decodeDirection(v),
                    quad.getSprite(),quad.hasShade()));
        }
        var sides=new EnumMap<Direction,List<BakedQuad>>(Direction.class);
        for (var face : Direction.values()) sides.put(face,model.getQuads(null,face,random));
        return new BasicBakedModel(shaped,sides,model.useAmbientOcclusion(),model.hasDepth(),model.isSideLit(),
                model.getParticleSprite(),model.getTransformation(),model.getOverrides());
    }
}
