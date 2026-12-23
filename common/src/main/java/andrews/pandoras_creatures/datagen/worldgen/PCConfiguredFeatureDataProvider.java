package andrews.pandoras_creatures.datagen.worldgen;

import andrews.pandoras_creatures.util.Reference;
import com.google.gson.JsonObject;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class PCConfiguredFeatureDataProvider implements DataProvider {
    private static final FlowerConfiguredFeatureDefinition[] FLOWER_FEATURES = new FlowerConfiguredFeatureDefinition[]{
            new FlowerConfiguredFeatureDefinition("dhania", "pandoras_creatures:dhania"),
            new FlowerConfiguredFeatureDefinition("hill_bloom", "pandoras_creatures:hill_bloom"),
            new FlowerConfiguredFeatureDefinition("horse_tail", "pandoras_creatures:horsetail")
    };

    private final PackOutput.PathProvider configuredFeaturePathProvider;

    public PCConfiguredFeatureDataProvider(PackOutput output) {
        this.configuredFeaturePathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "worldgen/feature");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput cachedOutput) {
        List<CompletableFuture<?>> futures = new ArrayList<>();
        for (FlowerConfiguredFeatureDefinition definition : FLOWER_FEATURES) {
            futures.add(DataProvider.saveStable(cachedOutput, createFlowerFeature(definition), configuredFeaturePathProvider.json(id(definition.name()))));
        }
        return CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Pandoras Creatures Configured Features";
    }

    private static JsonObject createFlowerFeature(FlowerConfiguredFeatureDefinition definition) {
        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:simple_block");

        JsonObject toPlace = new JsonObject();
        toPlace.addProperty("id", definition.blockId());
        root.add("to_place", toPlace);
        return root;
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Reference.MODID, path);
    }

    private record FlowerConfiguredFeatureDefinition(String name, String blockId) {
    }
}
