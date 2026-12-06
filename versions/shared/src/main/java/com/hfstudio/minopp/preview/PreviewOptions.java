package com.hfstudio.minopp.preview;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PreviewOptions(int players, String mode, Integer teams, boolean debug, List<String> script,
                             int sky, float pitch, Camera camera, Map<String, Integer> rules,
                             Map<String, Integer> deck) {
    public record Camera(double x, double y, double z) {
    }

    public static final List<String> MODES = List.of("classic", "no_mercy", "flip", "flex", "all_wild", "party");

    public PreviewOptions {
        script = List.copyOf(script);
        rules = Collections.unmodifiableMap(new LinkedHashMap<>(rules));
        deck = Collections.unmodifiableMap(new LinkedHashMap<>(deck));
    }

    public static boolean enabled() {
        return System.getProperty("minopp.worldPreview") != null;
    }

    public static PreviewOptions read() {
        int players;
        try {
            players = Math.max(2, Math.min(20, Integer.parseInt(System.getProperty("minopp.worldPreview"))));
        } catch (NumberFormatException error) {
            players = 4;
        }
        String teams = System.getProperty("minopp.previewTeams");
        String camera = System.getProperty("minopp.previewCam");
        Camera view = null;
        if (camera != null) {
            String[] values = camera.split(",");
            view = new Camera(Double.parseDouble(values[0]), Double.parseDouble(values[1]), Double.parseDouble(values[2]));
        }
        return new PreviewOptions(players, System.getProperty("minopp.previewMode", "classic"),
                teams == null ? null : Integer.parseInt(teams), System.getProperty("minopp.previewDebug") != null,
                List.of(System.getProperty("minopp.previewScript", "wild,wild_fifty_fifty,draw,wild_draw4,wild_color_roulette,wild,skip,draw").split(",")),
                Integer.getInteger("minopp.previewSky", 0), Float.parseFloat(System.getProperty("minopp.previewPitch", "42")),
                view, overrides("minopp.previewRules"), overrides("minopp.previewDeck"));
    }

    private static Map<String, Integer> overrides(String property) {
        Map<String, Integer> result = new LinkedHashMap<>();
        for (String spec : System.getProperty(property, "").split(",")) {
            int separator = spec.indexOf('=');
            if (separator > 0)
                result.put(spec.substring(0, separator), Integer.parseInt(spec.substring(separator + 1)));
        }
        return result;
    }
}
