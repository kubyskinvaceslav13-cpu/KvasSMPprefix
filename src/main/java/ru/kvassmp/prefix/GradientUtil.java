package ru.kvassmp.prefix;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;

import java.util.List;

public final class GradientUtil {

    private GradientUtil() {}

    public static Component animatedGradient(String text, List<String> hexColors, double phase) {
        if (text == null || text.isEmpty()) {
            return Component.empty();
        }
        if (hexColors == null || hexColors.isEmpty()) {
            return Component.text(text);
        }
        if (hexColors.size() == 1) {
            TextColor color = parseHex(hexColors.get(0));
            return Component.text(text).color(color);
        }

        List<TextColor> palette = hexColors.stream()
                .map(GradientUtil::parseHex)
                .toList();

        Component result = Component.empty();
        int len = text.length();

        for (int i = 0; i < len; i++) {
            double progress = ((double) i / Math.max(1, len - 1) + phase) % 1.0;
            if (progress < 0) progress += 1.0;

            double scaled = progress * palette.size();
            int idxA = (int) Math.floor(scaled) % palette.size();
            int idxB = (idxA + 1) % palette.size();
            double localT = scaled - Math.floor(scaled);

            TextColor c = lerp(palette.get(idxA), palette.get(idxB), localT);
            result = result.append(Component.text(String.valueOf(text.charAt(i))).color(c));
        }
        return result;
    }

    private static TextColor parseHex(String hex) {
        TextColor parsed = TextColor.fromHexString(hex.startsWith("#") ? hex : "#" + hex);
        return parsed != null ? parsed : TextColor.color(0xFFFFFF);
    }

    private static TextColor lerp(TextColor a, TextColor b, double t) {
        int r = (int) Math.round(a.red() + (b.red() - a.red()) * t);
        int g = (int) Math.round(a.green() + (b.green() - a.green()) * t);
        int bl = (int) Math.round(a.blue() + (b.blue() - a.blue()) * t);
        return TextColor.color(r, g, bl);
    }
}
