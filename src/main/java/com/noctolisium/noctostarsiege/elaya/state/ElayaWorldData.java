package com.noctolisium.noctostarsiege.elaya.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.noctolisium.noctostarsiege.elaya.ElayaModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.List;

/**
 * Нативное хранение лор-узлов и мировых точек ElayaPlus через SavedData MC 26.4.1.
 */
public class ElayaWorldData extends SavedData {
    public record LoreNode(String kind, BlockPos pos) {
        public static final Codec<LoreNode> CODEC = RecordCodecBuilder.create(inst -> inst.group(
                Codec.STRING.fieldOf("kind").forGetter(LoreNode::kind),
                BlockPos.CODEC.fieldOf("pos").forGetter(LoreNode::pos)
        ).apply(inst, LoreNode::new));
    }

    public static final Codec<ElayaWorldData> CODEC = RecordCodecBuilder.create(inst -> inst.group(
            LoreNode.CODEC.listOf().optionalFieldOf("lore_nodes", List.of()).forGetter(d -> d.loreNodes)
    ).apply(inst, ElayaWorldData::new));

    public static final SavedDataType<ElayaWorldData> TYPE =
            new SavedDataType<>(ElayaModule.id("world_data"), ElayaWorldData::new, CODEC, null);

    private final List<LoreNode> loreNodes;

    public ElayaWorldData() {
        this.loreNodes = new ArrayList<>();
    }

    public ElayaWorldData(List<LoreNode> loreNodes) {
        this.loreNodes = new ArrayList<>(loreNodes);
    }

    public static ServerLevel resolveOverworld(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld != null ? overworld : level;
    }

    public static ElayaWorldData get(ServerLevel level) {
        return resolveOverworld(level).getDataStorage().computeIfAbsent(TYPE);
    }

    public List<LoreNode> getLoreNodes() {
        return List.copyOf(loreNodes);
    }

    public void addLoreNode(String kind, BlockPos pos) {
        loreNodes.add(new LoreNode(kind, pos));
        setDirty();
    }

    public boolean removeNearestNode(BlockPos origin, double maxDistSq) {
        LoreNode best = null;
        double bestDist = maxDistSq;
        for (LoreNode node : loreNodes) {
            double d = node.pos().distSqr(origin);
            if (d <= bestDist) {
                bestDist = d;
                best = node;
            }
        }
        if (best != null) {
            loreNodes.remove(best);
            setDirty();
            return true;
        }
        return false;
    }
}
