package ru.kvassmp.prefix;

import java.util.List;

public record PrefixDefinition(
        String id,
        String label,
        String suffix,
        List<String> colors,
        double speed,
        String permission,
        String icon
) {}
