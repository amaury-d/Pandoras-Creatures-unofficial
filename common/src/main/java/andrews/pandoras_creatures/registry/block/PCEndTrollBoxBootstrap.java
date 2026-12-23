package andrews.pandoras_creatures.registry.block;

import andrews.pandoras_creatures.content.block.EndTrollBoxBlock;
import andrews.pandoras_creatures.registry.bootstrap.SharedRegistryRegistrar;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class PCEndTrollBoxBootstrap {
    private PCEndTrollBoxBootstrap() {
    }

    public static <H extends Supplier<? extends Block>> Map<String, H> registerBlocks(SharedRegistryRegistrar<Block, H> registrar) {
        LinkedHashMap<String, H> registeredBlocks = new LinkedHashMap<>();

        register(registeredBlocks, registrar, null);
        PCEndTrollBoxPalette.orderedColors().forEach(color -> register(registeredBlocks, registrar, color));

        return Collections.unmodifiableMap(registeredBlocks);
    }

    public static String blockId(@Nullable DyeColor color) {
        return color == null ? PCBlockIds.END_TROLL_BOX : PCBlockIds.endTrollBox(color.getName());
    }

    public static List<String> blockIds() {
        LinkedHashMap<String, String> ids = new LinkedHashMap<>();
        ids.put(blockId(null), blockId(null));
        PCEndTrollBoxPalette.orderedColors().forEach(color -> ids.put(blockId(color), blockId(color)));
        return List.copyOf(ids.keySet());
    }

    public static Block sourceBlock(@Nullable DyeColor color) {
        if (color == null) {
            return Blocks.SHULKER_BOX;
        }

        return switch (color) {
            case WHITE -> Blocks.DYED_SHULKER_BOX.white();
            case ORANGE -> Blocks.DYED_SHULKER_BOX.orange();
            case MAGENTA -> Blocks.DYED_SHULKER_BOX.magenta();
            case LIGHT_BLUE -> Blocks.DYED_SHULKER_BOX.lightBlue();
            case YELLOW -> Blocks.DYED_SHULKER_BOX.yellow();
            case LIME -> Blocks.DYED_SHULKER_BOX.lime();
            case PINK -> Blocks.DYED_SHULKER_BOX.pink();
            case GRAY -> Blocks.DYED_SHULKER_BOX.gray();
            case LIGHT_GRAY -> Blocks.DYED_SHULKER_BOX.lightGray();
            case CYAN -> Blocks.DYED_SHULKER_BOX.cyan();
            case PURPLE -> Blocks.DYED_SHULKER_BOX.purple();
            case BLUE -> Blocks.DYED_SHULKER_BOX.blue();
            case BROWN -> Blocks.DYED_SHULKER_BOX.brown();
            case GREEN -> Blocks.DYED_SHULKER_BOX.green();
            case RED -> Blocks.DYED_SHULKER_BOX.red();
            case BLACK -> Blocks.DYED_SHULKER_BOX.black();
        };
    }

    private static <H extends Supplier<? extends Block>> void register(Map<String, H> blocks,
            SharedRegistryRegistrar<Block, H> registrar,
            @Nullable DyeColor color) {
        String id = blockId(color);
        Block sourceBlock = sourceBlock(color);
        blocks.put(id, registrar.register(id, () -> new EndTrollBoxBlock(color, PCBlockBootstrap.properties(id, BlockBehaviour.Properties.ofFullCopy(sourceBlock)))));
    }
}
