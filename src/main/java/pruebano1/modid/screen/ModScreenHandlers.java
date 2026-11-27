package pruebano1.modid.screen;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import pruebano1.modid.Prueba_no1;

/**
 * Registra los tipos de ScreenHandler personalizados del mod.
 */
public final class ModScreenHandlers {

    public static final ExtendedScreenHandlerType<TerryBackpackScreenHandler, BackpackOpenData> TERRY_BACKPACK =
            Registry.register(
                    Registries.SCREEN_HANDLER,
                    Identifier.of(Prueba_no1.MOD_ID, "terry_backpack"),
                    new ExtendedScreenHandlerType<>(TerryBackpackScreenHandler::new, BackpackOpenData.CODEC)
            );

    private ModScreenHandlers() {
    }

    public static void registerScreenHandlers() {
        Prueba_no1.LOGGER.info("Registrando ScreenHandlers para " + Prueba_no1.MOD_ID);
    }

    public record BackpackOpenData(int tierOrdinal, boolean offhand, int hotbarSlot) {
        public static final PacketCodec<RegistryByteBuf, BackpackOpenData> CODEC = PacketCodec.tuple(
                PacketCodecs.VAR_INT, BackpackOpenData::tierOrdinal,
                PacketCodecs.BOOLEAN, BackpackOpenData::offhand,
                PacketCodecs.VAR_INT, BackpackOpenData::hotbarSlot,
                BackpackOpenData::new
        );
    }
}
