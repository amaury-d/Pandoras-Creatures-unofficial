package andrews.pandoras_creatures.gametest;

import andrews.pandoras_creatures.entities.EndTrollEntity;
import andrews.pandoras_creatures.registry.structure.PCStructureIds;
import andrews.pandoras_creatures.world.structures.end_prison.EndPrisonPieces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

import java.util.Optional;

/**
 * Valida en un servidor real que la estructura End Prison (la unica del mod)
 * se carga desde datapack y puede generarse de verdad (jigsaw + piezas).
 * Registrada desde el catalogo compartido mediante el adaptador de cada loader.
 */
public final class EndPrisonStructureGameTests {

    private EndPrisonStructureGameTests() {
    }

    public static void structureAndStructureSetAreLoadedFromDatapack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Structure endPrison = structures.getValue(PCStructureIds.id(PCStructureIds.END_PRISON));
        helper.assertTrue(endPrison != null, "End Prison structure JSON should load into the structure registry");

        Registry<StructureSet> structureSets = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        StructureSet endPrisonSet = structureSets.getValue(PCStructureIds.id(PCStructureIds.END_PRISON));
        helper.assertTrue(endPrisonSet != null, "End Prison structure_set JSON should load into the structure_set registry");
        helper.assertTrue(endPrisonSet != null && !endPrisonSet.structures().isEmpty(),
                "End Prison structure_set should reference at least one structure");
        helper.succeed();
    }

    public static void structureTemplatesLoadWithRealSize(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();

        Optional<StructureTemplate> body = level.getStructureTemplateManager().get(PCStructureIds.id(PCStructureIds.END_PRISON_BODY_TEMPLATE));
        Optional<StructureTemplate> ship = level.getStructureTemplateManager().get(net.minecraft.resources.Identifier.parse(andrews.pandoras_creatures.world.structures.end_prison.EndPrisonBehaviorRules.VANILLA_SHIP_TEMPLATE));

        helper.assertTrue(body.isPresent(), "End Prison body template NBT should load");
        helper.assertTrue(ship.isPresent(), "Vanilla End City ship template NBT should load");
        helper.assertTrue(body.isPresent() && body.get().getSize().getX() > 0 && body.get().getSize().getY() > 0,
                "End Prison body template should have a real size");
        helper.assertTrue(ship.isPresent() && ship.get().getSize().getX() > 0 && ship.get().getSize().getY() > 0,
                "End Prison ship template should have a real size");
        helper.succeed();
    }

    public static void structureGeneratesValidStartWithPieces(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Optional<Holder.Reference<Structure>> endPrison = structures.get(PCStructureIds.id(PCStructureIds.END_PRISON));
        helper.assertTrue(endPrison.isPresent(), "End Prison structure must exist to test generation");

        ChunkGenerator generator = level.getChunkSource().getGenerator();
        BlockPos origin = helper.absolutePos(BlockPos.ZERO);
        StructureStart start = endPrison.get().value().generate(
                endPrison.get(),
                level.dimension(),
                level.registryAccess(),
                generator,
                generator.getBiomeSource(),
                level.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED),
                level.getChunkSource().randomState(),
                level.getStructureTemplateManager(),
                level.getSeed(),
                new ChunkPos(origin.getX() >> 4, origin.getZ() >> 4),
                0,
                level,
                biome -> true);

        helper.assertTrue(start.isValid(), "End Prison should produce a valid structure start (jigsaw + pieces)");
        helper.assertTrue(!start.getPieces().isEmpty(), "End Prison structure start should contain generated pieces");
        helper.succeed();
    }

    public static void generatedShipUsesOfficialProximity(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "The End dimension must be loaded for ship proximity validation");
        if (end == null) {
            return;
        }

        Registry<Structure> structures = end.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Holder.Reference<Structure> endPrisonHolder = structures.get(PCStructureIds.id(PCStructureIds.END_PRISON))
                .orElse(null);
        helper.assertTrue(endPrisonHolder != null, "End Prison must exist for ship proximity validation");
        if (endPrisonHolder == null) {
            return;
        }
        Structure endPrison = endPrisonHolder.value();

        ChunkGenerator generator = end.getChunkSource().getGenerator();
        BlockPos assignedOrigin = helper.absolutePos(BlockPos.ZERO);
        int baseChunkX = 1_024 + Math.floorMod(assignedOrigin.getX(), 10_000);
        int baseChunkZ = 1_024 + Math.floorMod(assignedOrigin.getZ(), 10_000);
        StructureStart startWithShip = null;
        EndPrisonPieces.Piece generatedShip = null;
        PoolElementStructurePiece bodyPiece = null;

        for (int attempt = 0; attempt < 128 && generatedShip == null; attempt++) {
            ChunkPos candidate = new ChunkPos(baseChunkX + attempt * 4, baseChunkZ);
            StructureStart candidateStart = endPrison.generate(
                    endPrisonHolder, Level.END, end.registryAccess(), generator, generator.getBiomeSource(),
                    end.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED),
                    end.getChunkSource().randomState(), end.getStructureTemplateManager(), end.getSeed(),
                    candidate, 0, end, biome -> true);
            if (!candidateStart.isValid() || candidateStart.getPieces().isEmpty()
                    || !(candidateStart.getPieces().get(0) instanceof PoolElementStructurePiece candidateBody)) {
                continue;
            }
            for (net.minecraft.world.level.levelgen.structure.StructurePiece piece : candidateStart.getPieces()) {
                if (piece instanceof EndPrisonPieces.Piece ship) {
                    startWithShip = candidateStart;
                    generatedShip = ship;
                    bodyPiece = candidateBody;
                    break;
                }
            }
        }

        helper.assertTrue(startWithShip != null && generatedShip != null && bodyPiece != null,
                "A generated End Prison should include its official one-in-three ship within 128 deterministic candidates");
        if (generatedShip == null || bodyPiece == null) {
            return;
        }

        BlockPos expectedPosition = officialShipPosition(bodyPiece.getPosition(), bodyPiece.getRotation());
        Rotation expectedRotation = officialShipRotation(bodyPiece.getRotation());
        BoundingBox expectedBox = new EndPrisonPieces.Piece(end.getStructureTemplateManager(), expectedPosition, expectedRotation)
                .getBoundingBox();
        BoundingBox actualBox = generatedShip.getBoundingBox();
        helper.assertTrue(sameBox(actualBox, expectedBox),
                "Generated ship must retain the official position beside End Prison; expected=" + expectedBox
                        + ", actual=" + actualBox + ", body=" + bodyPiece.getBoundingBox());
        helper.succeed();
    }

    public static void naturallyPlacedEndPrisonContainsEndTroll(GameTestHelper helper) {
        ServerLevel end = helper.getLevel().getServer().getLevel(Level.END);
        helper.assertTrue(end != null, "The End dimension must be loaded for natural structure validation");
        if (end == null) {
            return;
        }

        Registry<Structure> structures = end.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        Holder.Reference<Structure> endPrisonHolder = structures.get(PCStructureIds.id(PCStructureIds.END_PRISON))
                .orElse(null);
        helper.assertTrue(endPrisonHolder != null, "End Prison must be present in the runtime structure registry");
        if (endPrisonHolder == null) {
            return;
        }
        Structure endPrison = endPrisonHolder.value();

        Registry<StructureSet> structureSets = end.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET);
        StructureSet endPrisonSet = structureSets.get(PCStructureIds.id(PCStructureIds.END_PRISON))
                .map(Holder.Reference::value)
                .orElse(null);
        helper.assertTrue(endPrisonSet != null && endPrisonSet.placement() instanceof RandomSpreadStructurePlacement,
                "End Prison must use its random-spread placement contract");
        if (endPrisonSet == null || !(endPrisonSet.placement() instanceof RandomSpreadStructurePlacement placement)) {
            return;
        }

        helper.assertTrue(!end.getChunkSource().getGeneratorState().getPlacementsForStructure(endPrisonHolder).isEmpty(),
                "End Prison placement must be connected to The End chunk generator state");

        ChunkGenerator generator = end.getChunkSource().getGenerator();
        StructureStart naturalStart = null;
        ChunkPos naturalStartChunk = null;
        int eligibleCandidates = 0;
        int allowedBiomeCandidates = 0;
        BlockPos assignedOrigin = helper.absolutePos(BlockPos.ZERO);
        int firstRegionX = 64 + Math.floorMod(assignedOrigin.getX(), 1_000);
        int firstRegionZ = 64 + Math.floorMod(assignedOrigin.getZ(), 1_000);
        for (int regionX = firstRegionX; regionX < firstRegionX + 10 && naturalStart == null; regionX++) {
            for (int regionZ = firstRegionZ; regionZ < firstRegionZ + 9; regionZ++) {
                ChunkPos candidate = placement.getPotentialStructureChunk(
                        end.getSeed(),
                        regionX * placement.spacing(),
                        regionZ * placement.spacing());
                if (!placement.isStructureChunk(end.getChunkSource().getGeneratorState(), candidate.x(), candidate.z())) {
                    continue;
                }
                eligibleCandidates++;

                BlockPos biomePos = new BlockPos(candidate.getMiddleBlockX(), 120, candidate.getMiddleBlockZ());
                if (!endPrison.biomes().contains(end.getBiome(biomePos))) {
                    continue;
                }
                allowedBiomeCandidates++;

                StructureStart candidateStart = endPrison.generate(
                        endPrisonHolder,
                        Level.END,
                        end.registryAccess(),
                        generator,
                        generator.getBiomeSource(),
                        end.getChunkSource().randomState().createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED),
                        end.getChunkSource().randomState(),
                        end.getStructureTemplateManager(),
                        end.getSeed(),
                        candidate,
                        0,
                        end,
                        endPrison.biomes()::contains);
                if (candidateStart.isValid()) {
                    naturalStart = candidateStart;
                    naturalStartChunk = candidate;
                    break;
                }
            }
        }

        helper.assertTrue(naturalStart != null,
                "End Prison should generate from a natural outer-End candidate; eligible=" + eligibleCandidates
                        + ", allowed-biome=" + allowedBiomeCandidates);
        if (naturalStart == null) {
            return;
        }
        helper.assertTrue(naturalStartChunk != null && Math.abs(naturalStartChunk.x()) > 64,
                "Natural End Prison candidate should be outside the central End island");

        StructureStart generatedStart = naturalStart;
        helper.assertTrue(generatedStart.getPieces().get(0) instanceof PoolElementStructurePiece,
                "Natural End Prison start must begin with its jigsaw body piece");
        if (!(generatedStart.getPieces().get(0) instanceof PoolElementStructurePiece)) {
            return;
        }

        PoolElementStructurePiece bodyPiece = (PoolElementStructurePiece) generatedStart.getPieces().get(0);
        net.minecraft.world.phys.Vec3 relativeTrollPosition = StructureTemplate.transform(
                new net.minecraft.world.phys.Vec3(
                        andrews.pandoras_creatures.world.structures.end_prison.EndPrisonBehaviorRules.END_TROLL_X,
                        andrews.pandoras_creatures.world.structures.end_prison.EndPrisonBehaviorRules.END_TROLL_Y,
                        andrews.pandoras_creatures.world.structures.end_prison.EndPrisonBehaviorRules.END_TROLL_Z),
                net.minecraft.world.level.block.Mirror.NONE,
                bodyPiece.getRotation(),
                BlockPos.ZERO);
        net.minecraft.world.phys.Vec3 expectedTrollPosition = relativeTrollPosition.add(
                bodyPiece.getPosition().getX(),
                bodyPiece.getPosition().getY(),
                bodyPiece.getPosition().getZ());
        net.minecraft.world.level.levelgen.structure.BoundingBox box = generatedStart.getBoundingBox();
        for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
            for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                end.setChunkForced(chunkX, chunkZ, true);
                end.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, true);
            }
        }

        helper.runAfterDelay(20L, () -> {
            end.getServer().setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
            end.getEntities(
                    EntityTypeTest.forClass(EndTrollEntity.class),
                    entity -> box.isInside(entity.blockPosition())
            ).forEach(EndTrollEntity::discard);
            for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
                for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                    ChunkPos chunkPos = new ChunkPos(chunkX, chunkZ);
                    net.minecraft.world.level.levelgen.structure.BoundingBox chunkBox =
                            new net.minecraft.world.level.levelgen.structure.BoundingBox(
                                    chunkPos.getMinBlockX(),
                                    end.getMinY(),
                                    chunkPos.getMinBlockZ(),
                                    chunkPos.getMaxBlockX(),
                                    end.getMaxY(),
                                    chunkPos.getMaxBlockZ());
                    generatedStart.placeInChunk(
                            end,
                            end.structureManager(),
                            generator,
                            end.getRandom(),
                            chunkBox,
                            chunkPos);
                }
            }

            helper.runAfterDelay(1L, () -> {
                java.util.List<? extends EndTrollEntity> structuralEndTrolls = end.getEntities(
                        EntityTypeTest.forClass(EndTrollEntity.class),
                        entity -> box.isInside(entity.blockPosition()));
                helper.assertTrue(structuralEndTrolls.size() == 1,
                        "End Prison should create exactly one structural End Troll; in-structure="
                                + structuralEndTrolls.size());
                if (structuralEndTrolls.size() == 1) {
                    EndTrollEntity endTroll = structuralEndTrolls.get(0);
                    helper.assertTrue(endTroll.position().distanceToSqr(expectedTrollPosition) < 0.01D,
                            "Structural End Troll must retain the official template position");
                    helper.assertTrue(endTroll.getHealth() == andrews.pandoras_creatures.world.structures.end_prison.EndPrisonBehaviorRules.END_TROLL_HEALTH,
                            "Structural End Troll must retain the official 200 health");
                    helper.assertTrue(endTroll.isPersistenceRequired(),
                            "Structural End Troll must remain persistent");
                    helper.assertTrue(!endTroll.isEntityStanding() && !endTroll.hasScreamed(),
                            "Structural End Troll must begin seated and without having screamed");
                }
                for (int chunkX = box.minX() >> 4; chunkX <= box.maxX() >> 4; chunkX++) {
                    for (int chunkZ = box.minZ() >> 4; chunkZ <= box.maxZ() >> 4; chunkZ++) {
                        end.setChunkForced(chunkX, chunkZ, false);
                    }
                }
                helper.succeed();
            });
        });
    }

    private static BlockPos officialShipPosition(BlockPos bodyPosition, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new BlockPos(bodyPosition.getX() + 20, 123, bodyPosition.getZ() + 33);
            case COUNTERCLOCKWISE_90 -> new BlockPos(bodyPosition.getX() - 20, 123, bodyPosition.getZ() - 33);
            case CLOCKWISE_180 -> new BlockPos(bodyPosition.getX() - 5, 123, bodyPosition.getZ() + 8);
            default -> new BlockPos(bodyPosition.getX() + 5, 123, bodyPosition.getZ() - 8);
        };
    }

    private static Rotation officialShipRotation(Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> Rotation.CLOCKWISE_180;
            case COUNTERCLOCKWISE_90 -> Rotation.NONE;
            case CLOCKWISE_180 -> Rotation.CLOCKWISE_90;
            default -> Rotation.COUNTERCLOCKWISE_90;
        };
    }

    private static boolean sameBox(BoundingBox first, BoundingBox second) {
        return first.minX() == second.minX() && first.minY() == second.minY() && first.minZ() == second.minZ()
                && first.maxX() == second.maxX() && first.maxY() == second.maxY() && first.maxZ() == second.maxZ();
    }
}
