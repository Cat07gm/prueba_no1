package pruebano1.modid.mixin;

import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.structure.PoolStructurePiece;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import pruebano1.modid.compat.WaystonesIntegration;
import pruebano1.modid.world.SinglePoolElementIdAccess;

import java.util.List;

@Mixin(targets = "net.minecraft.structure.pool.StructurePoolBasedGenerator$StructurePoolGenerator", priority = 1100)
public abstract class VillageWaystoneGuaranteeMixin {

    @Shadow
    @Final
    private Registry<StructurePool> registry;

    @Shadow
    @Final
    private List<? super PoolStructurePiece> children;

    @Unique
    private boolean pruebaNo1$confirmedWaystonePiece;

    @ModifyArg(
            method = "generatePiece(Lnet/minecraft/structure/PoolStructurePiece;Lorg/apache/commons/lang3/mutable/MutableObject;IZLnet/minecraft/world/HeightLimitView;Lnet/minecraft/world/gen/noise/NoiseConfig;Lnet/minecraft/structure/pool/alias/StructurePoolAliasLookup;Lnet/minecraft/structure/StructureLiquidSettings;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/registry/Registry;getOptional(Lnet/minecraft/registry/RegistryKey;)Ljava/util/Optional;"
            )
    )
    private RegistryKey<StructurePool> pruebaNo1$retryVillageWaystoneUntilPlaced(RegistryKey<StructurePool> poolKey) {
        if (poolKey == null) {
            return null;
        }
        String path = poolKey.getValue().getPath();
        if ("minecraft".equals(poolKey.getValue().getNamespace())
                && path.startsWith("village/")
                && path.contains("/zombie/")) {
            Identifier normalId = Identifier.ofVanilla(path.replace("/zombie/", "/"));
            RegistryKey<StructurePool> normalKey = RegistryKey.of(RegistryKeys.TEMPLATE_POOL, normalId);
            if (this.registry.getOptional(normalKey).isPresent()) {
                poolKey = normalKey;
                path = normalId.getPath();
            }
        }
        if (!WaystonesIntegration.isLoaded() || this.pruebaNo1$confirmedWaystonePiece) {
            return poolKey;
        }
        if (!path.endsWith("/houses") || path.contains("/zombie/")) {
            return poolKey;
        }

        for (Object child : this.children) {
            if (child instanceof PoolStructurePiece piece
                    && piece.getPoolElement() instanceof SinglePoolElementIdAccess access) {
                Identifier id = access.pruebaNo1$getLocationId();
                if (id != null && WaystonesIntegration.MOD_ID.equals(id.getNamespace())) {
                    this.pruebaNo1$confirmedWaystonePiece = true;
                    return poolKey;
                }
            }
        }

        String waystonePath = path.substring(0, path.length() - "/houses".length()) + "/waystones";
        Identifier waystonePoolId = Identifier.of(WaystonesIntegration.MOD_ID, waystonePath);
        RegistryKey<StructurePool> waystonePoolKey = RegistryKey.of(RegistryKeys.TEMPLATE_POOL, waystonePoolId);
        return this.registry.getOptional(waystonePoolKey).isPresent() ? waystonePoolKey : poolKey;
    }
}
