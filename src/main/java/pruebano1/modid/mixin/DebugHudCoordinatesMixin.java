package pruebano1.modid.mixin;

import net.minecraft.client.gui.hud.DebugHud;
import net.minecraft.util.Formatting;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Colorea las coordenadas en la pantalla F3 para facilitar su lectura rápida por eje. */
@Mixin(DebugHud.class)
public abstract class DebugHudCoordinatesMixin {

    @Inject(method = "getLeftText", at = @At("RETURN"))
    private void pruebaNo1$colorCoordinates(CallbackInfoReturnable<List<String>> cir) {
        List<String> lines = cir.getReturnValue();
        if (lines == null || lines.isEmpty()) {
            return;
        }
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.indexOf('\u00A7') >= 0) {
                continue;
            }
            if (line.startsWith("XYZ: ")) {
                String colored = formatXyzLine(line);
                if (colored != null) {
                    lines.set(i, colored);
                }
            } else if (line.startsWith("Block: ")) {
                String colored = formatBlockOrChunkLine(line, "Block: ", Formatting.YELLOW, true);
                if (colored != null) {
                    lines.set(i, colored);
                }
            } else if (line.startsWith("Chunk: ")) {
                String colored = formatBlockOrChunkLine(line, "Chunk: ", Formatting.LIGHT_PURPLE, false);
                if (colored != null) {
                    lines.set(i, colored);
                }
            } else if (line.startsWith("Chunk-relative: ")) {
                String colored = formatSimpleThreeAxisLine(line, "Chunk-relative: ", Formatting.YELLOW);
                if (colored != null) {
                    lines.set(i, colored);
                }
            }
        }
    }

    @Nullable
    private static String formatXyzLine(String line) {
        String body = line.substring(5);
        int firstSep = body.indexOf(" / ");
        if (firstSep <= 0) {
            return null;
        }
        int secondSep = body.indexOf(" / ", firstSep + 3);
        if (secondSep <= firstSep + 3) {
            return null;
        }
        String x = body.substring(0, firstSep);
        String y = body.substring(firstSep + 3, secondSep);
        String z = body.substring(secondSep + 3);
        return Formatting.GOLD + "XYZ: "
                + Formatting.RED + x
                + Formatting.GRAY + " / "
                + Formatting.GREEN + y
                + Formatting.GRAY + " / "
                + Formatting.AQUA + z
                + Formatting.RESET;
    }

    @Nullable
    private static String formatSimpleThreeAxisLine(String line, String prefix, Formatting labelColor) {
        String body = line.substring(prefix.length());
        String coloredAxes = colorThreeSpaceTokens(body);
        if (coloredAxes == null) {
            return null;
        }
        return labelColor + prefix + coloredAxes + Formatting.RESET;
    }

    @Nullable
    private static String formatBlockOrChunkLine(
            String line,
            String prefix,
            Formatting labelColor,
            boolean colorThreeBracketTokens
    ) {
        String body = line.substring(prefix.length());
        int bracketIdx = body.indexOf(" [");
        String mainPart = bracketIdx >= 0 ? body.substring(0, bracketIdx) : body;
        String coloredMain = colorThreeSpaceTokens(mainPart);
        if (coloredMain == null) {
            return null;
        }
        if (bracketIdx < 0) {
            return labelColor + prefix + coloredMain + Formatting.RESET;
        }
        String bracketRest = body.substring(bracketIdx + 2);
        if (colorThreeBracketTokens && bracketRest.endsWith("]")) {
            String inner = bracketRest.substring(0, bracketRest.length() - 1);
            String coloredInner = colorThreeSpaceTokens(inner);
            if (coloredInner != null) {
                return labelColor + prefix + coloredMain
                        + Formatting.GRAY + " [" + coloredInner + Formatting.GRAY + "]"
                        + Formatting.RESET;
            }
        }
        return labelColor + prefix + coloredMain
                + Formatting.GRAY + " [" + bracketRest
                + Formatting.RESET;
    }

    @Nullable
    private static String colorThreeSpaceTokens(String text) {
        int s1 = text.indexOf(' ');
        if (s1 <= 0) {
            return null;
        }
        int s2 = text.indexOf(' ', s1 + 1);
        if (s2 <= s1 + 1 || text.indexOf(' ', s2 + 1) >= 0) {
            return null;
        }
        String x = text.substring(0, s1);
        String y = text.substring(s1 + 1, s2);
        String z = text.substring(s2 + 1);
        return Formatting.RED + x + " " + Formatting.GREEN + y + " " + Formatting.AQUA + z;
    }
}
