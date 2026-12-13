package com.craftwar.holograms;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Particle;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Display;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

public class HologramCommand implements CommandExecutor, TabCompleter {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("fire", "FLAME"), Map.entry("fuego", "FLAME"),
            Map.entry("heart", "HEART"), Map.entry("hearts", "HEART"),
            Map.entry("corazon", "HEART"), Map.entry("corazones", "HEART"),
            Map.entry("snow", "SNOWFLAKE"), Map.entry("nieve", "SNOWFLAKE"), Map.entry("copos", "SNOWFLAKE"),
            Map.entry("lluvia", "RAIN"), Map.entry("agua", "FALLING_WATER"),
            Map.entry("humo", "SMOKE"), Map.entry("magia", "WITCH"), Map.entry("estrellas", "END_ROD"));

    private static final List<String> SUBS = List.of(
            "create", "delete", "list", "info", "tp", "movehere", "addline", "setline", "removeline",
            "scale", "billboard", "bg", "shadow", "seethrough", "align", "viewrange", "linewidth",
            "rotate", "effect", "move", "path", "particles", "shapes", "presets", "reload", "help");

    private static final List<String> EFFECT_KEYS = List.of(
            "shape=", "count=", "r=", "rx=", "ry=", "rz=", "speed=", "y=", "spin=", "extra=");

    private static List<String> particleNameCache;

    private final CraftWarHolograms plugin;
    private final HologramManager mgr;

    public HologramCommand(CraftWarHolograms plugin) {
        this.plugin = plugin;
        this.mgr = plugin.getManager();
    }

    // ---------- Utilidades ----------

    private static String esc(String s) {
        return MM.escapeTags(s);
    }

    private void msg(CommandSender s, String m) {
        s.sendMessage(MM.deserialize("<gradient:#ff5555:#ffaa00><bold>CraftWar</bold></gradient> <dark_gray>»</dark_gray> " + m));
    }

    private void raw(CommandSender s, String m) {
        s.sendMessage(MM.deserialize(m));
    }

    private static String join(String[] a, int from) {
        return String.join(" ", Arrays.copyOfRange(a, from, a.length));
    }

    private static void need(String[] a, int n) {
        if (a.length < n) throw new IllegalArgumentException("uso");
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    private static Particle parseParticle(String s) {
        String key = s.toLowerCase(Locale.ROOT);
        String real = ALIASES.getOrDefault(key, s.toUpperCase(Locale.ROOT));
        return ParticleCompat.find(real);
    }

    private static List<String> particleNames() {
        if (particleNameCache == null) {
            List<String> l = ParticleCompat.allNames();
            l.addAll(ALIASES.keySet());
            particleNameCache = l;
        }
        return particleNameCache;
    }

    private static int parseBg(String s) {
        if (s.equalsIgnoreCase("none")) return 0;
        String hex = s.startsWith("#") ? s.substring(1) : s;
        if (hex.length() == 6) return (0x80 << 24) | Integer.parseInt(hex, 16);
        if (hex.length() == 8) return (int) Long.parseLong(hex, 16);
        throw new IllegalArgumentException("bg");
    }

    private static List<String> filter(List<String> options, String prefix) {
        String p = prefix.toLowerCase(Locale.ROOT);
        return options.stream().filter(o -> o.toLowerCase(Locale.ROOT).startsWith(p)).collect(Collectors.toList());
    }

    // ---------- Comandos ----------

    @Override
    public boolean onCommand(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 0) {
            help(s, a);
            return true;
        }
        String sub = a[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help", "ayuda" -> help(s, a);
            case "list", "lista" -> list(s);
            case "particles", "particulas" -> particles(s);
            case "shapes", "formas" -> shapes(s);
            case "presets" -> presets(s);
            case "reload" -> {
                mgr.reload();
                msg(s, "<green>Configuración y hologramas recargados.");
            }
            case "create", "crear" -> create(s, a);
            case "effect", "efecto" -> effect(s, a);
            case "move", "mover", "movimiento" -> move(s, a);
            case "path", "ruta" -> path(s, a);
            default -> edit(s, sub, a);
        }
        return true;
    }

    private void help(CommandSender s, String[] a) {
        boolean page2 = a.length > 1 && a[1].equals("2");
        String[] lines;
        if (!page2) {
            msg(s, "<yellow>Comandos (1/2):");
            lines = new String[]{
                    "/cwh create <nombre> [texto]",
                    "/cwh delete|info|tp|movehere <nombre>",
                    "/cwh addline <nombre> <texto>",
                    "/cwh setline <nombre> <n> <texto>",
                    "/cwh removeline <nombre> <n>",
                    "/cwh scale <nombre> <tamaño>  (ej: 30)",
                    "/cwh viewrange <nombre> <x64 bloques>",
                    "/cwh billboard <nombre> center|fixed|vertical|horizontal",
                    "/cwh bg <nombre> none|#RRGGBB|#AARRGGBB",
                    "/cwh shadow|seethrough <nombre> true|false",
                    "/cwh align <nombre> center|left|right",
                    "/cwh rotate <nombre> <yaw> <pitch>",
                    "/cwh list | reload",
                    "Escribe /cwh help 2 para efectos y movimientos"
            };
        } else {
            msg(s, "<yellow>Comandos (2/2):");
            lines = new String[]{
                    "/cwh effect add <nombre> <particula> [forma=helice count=60 r=3 ry=8 speed=0 y=0 spin=1 extra=#ff0000]",
                    "/cwh effect preset <nombre> <preset>   (ver /cwh presets)",
                    "/cwh effect remove <nombre> <n> | clear | list",
                    "/cwh particles | shapes | presets",
                    "/cwh move add <nombre> <tipo> [velocidad] [amplitud]",
                    "/cwh move types  (lista de movimientos)",
                    "/cwh move remove <nombre> <n> | clear | list",
                    "/cwh path add|clear|list <nombre>  (ruta para el movimiento 'ruta')"
            };
        }
        for (String l : lines) raw(s, "<gray> " + esc(l));
        if (!page2) raw(s, "<dark_gray> Texto: acepta &c, &l, &#ff8800 y MiniMessage.");
    }

    private void list(CommandSender s) {
        if (mgr.all().isEmpty()) {
            msg(s, "<gray>No hay hologramas. Crea uno con <white>/cwh create <nombre>");
            return;
        }
        msg(s, "<yellow>Hologramas (" + mgr.all().size() + "):");
        for (Hologram h : mgr.all()) {
            String w = h.location.getWorld() == null ? "?" : h.location.getWorld().getName();
            raw(s, "<gray> - <white>" + esc(h.name) + " <dark_gray>[" + w + " "
                    + h.location.getBlockX() + " " + h.location.getBlockY() + " " + h.location.getBlockZ() + "]");
        }
    }

    private void particles(CommandSender s) {
        List<String> names = particleNames();
        msg(s, "<yellow>Partículas disponibles (" + names.size() + "):");
        raw(s, "<gray>" + esc(String.join(", ", names)));
    }

    private void shapes(CommandSender s) {
        msg(s, "<yellow>Formas de efecto (usa forma=<nombre>):");
        for (EffectShape sh : EffectShape.values()) {
            raw(s, "<white> " + sh.es() + " <gray>- " + esc(sh.description()));
        }
    }

    private void presets(CommandSender s) {
        msg(s, "<yellow>Presets de efectos (/cwh effect preset <holograma> <preset>):");
        raw(s, "<gray>" + esc(String.join(", ", EffectPresets.names())));
    }

    private void moveTypes(CommandSender s) {
        msg(s, "<yellow>Movimientos (/cwh move add <holograma> <tipo> [velocidad] [amplitud]):");
        for (MoveType t : MoveType.values()) {
            raw(s, "<white> " + t.es() + " <gray>- " + esc(t.description()));
        }
        raw(s, "<dark_gray> Puedes combinar varios a la vez. Velocidad negativa = al revés.");
    }

    private void create(CommandSender s, String[] a) {
        if (!(s instanceof Player p)) {
            msg(s, "<red>Solo un jugador puede crear hologramas.");
            return;
        }
        if (a.length < 2) {
            msg(s, "<red>Uso: <white>/cwh create <nombre> [texto]");
            return;
        }
        if (!a[1].matches("[a-zA-Z0-9_-]+")) {
            msg(s, "<red>El nombre solo puede tener letras, números, _ y -");
            return;
        }
        if (mgr.get(a[1]) != null) {
            msg(s, "<red>Ya existe un holograma con ese nombre.");
            return;
        }
        String text = a.length > 2 ? join(a, 2) : "&6&lCraftWar";
        mgr.create(a[1], p.getLocation(), text);
        msg(s, "<green>Holograma <white>" + esc(a[1].toLowerCase(Locale.ROOT)) + "<green> creado. Prueba <white>/cwh scale " + esc(a[1]) + " 30");
    }

    private void info(CommandSender s, Hologram h) {
        msg(s, "<yellow>Holograma <white>" + esc(h.name));
        raw(s, "<gray> Escala: <white>" + h.scale + " <gray>| Alcance: <white>" + h.viewRange
                + " <gray>(" + Math.round(h.viewRange * 64) + " bloques) | Billboard: <white>" + h.billboard);
        int i = 1;
        for (String l : h.lines) {
            raw(s, "<dark_gray> " + (i++) + ". <white>" + esc(l));
        }
        raw(s, "<gray> Efectos: <white>" + h.effects.size() + " <gray>| Movimientos: <white>" + h.movements.size()
                + " <gray>| Puntos de ruta: <white>" + h.waypoints.size());
    }

    // ---------- Efectos ----------

    private void parseEffectArgs(ParticleEffect e, String[] a, int from) {
        String[] positional = {"count", "rx", "ry", "rz", "speed", "y", "extra"};
        int pos = 0;
        for (int i = from; i < a.length; i++) {
            String tok = a[i];
            String key;
            String val;
            int eq = tok.indexOf('=');
            if (eq > 0) {
                key = tok.substring(0, eq).toLowerCase(Locale.ROOT);
                val = tok.substring(eq + 1);
            } else {
                if (pos >= positional.length) throw new IllegalArgumentException("args");
                key = positional[pos++];
                val = tok;
            }
            setEffectField(e, key, val);
        }
    }

    private void setEffectField(ParticleEffect e, String key, String val) {
        switch (key) {
            case "count", "cantidad", "n" -> e.count = Integer.parseInt(val);
            case "rx" -> e.rx = Double.parseDouble(val);
            case "ry", "alto", "h" -> e.ry = Double.parseDouble(val);
            case "rz" -> e.rz = Double.parseDouble(val);
            case "r", "radio" -> {
                double d = Double.parseDouble(val);
                e.rx = d;
                e.rz = d;
            }
            case "speed", "vel", "velocidad" -> e.speed = Double.parseDouble(val);
            case "y", "yoffset" -> e.yOffset = Double.parseDouble(val);
            case "spin", "giro" -> e.spin = Double.parseDouble(val);
            case "shape", "forma" -> {
                EffectShape sh = EffectShape.parse(val);
                if (sh == null) throw new IllegalArgumentException("forma");
                e.shape = sh;
            }
            case "extra", "color", "material" -> e.extra = val;
            default -> throw new IllegalArgumentException("clave");
        }
    }

    private void effect(CommandSender s, String[] a) {
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/cwh effect <add|preset|remove|clear|list> <nombre> ...");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        try {
            switch (action) {
                case "add" -> {
                    need(a, 4);
                    Particle p = parseParticle(a[3]);
                    if (p == null) {
                        msg(s, "<red>Partícula desconocida. Mira <white>/cwh particles");
                        return;
                    }
                    if (!ParticleEffect.isSupported(p)) {
                        msg(s, "<red>Esa partícula necesita datos especiales y no está soportada.");
                        return;
                    }
                    ParticleEffect e = new ParticleEffect(p);
                    parseEffectArgs(e, a, 4);
                    e.count = Math.max(1, e.count);
                    h.effects.add(e);
                    msg(s, "<green>Efecto <white>" + ParticleCompat.name(p).toLowerCase(Locale.ROOT) + "<green> ("
                            + e.shape.es() + ") añadido.");
                }
                case "preset" -> {
                    need(a, 4);
                    List<ParticleEffect> list = EffectPresets.create(a[3]);
                    if (list == null || list.isEmpty()) {
                        msg(s, "<red>Preset desconocido. Mira <white>/cwh presets");
                        return;
                    }
                    h.effects.addAll(list);
                    msg(s, "<green>Preset <white>" + esc(a[3]) + "<green> añadido (" + list.size() + " efectos).");
                }
                case "remove" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.effects.size()) throw new IllegalArgumentException("idx");
                    h.effects.remove(i - 1);
                    msg(s, "<green>Efecto eliminado.");
                }
                case "clear" -> {
                    h.effects.clear();
                    msg(s, "<green>Todos los efectos eliminados.");
                }
                case "list" -> {
                    if (h.effects.isEmpty()) {
                        msg(s, "<gray>Este holograma no tiene efectos.");
                    }
                    int i = 1;
                    for (ParticleEffect e : h.effects) {
                        raw(s, "<dark_gray> " + (i++) + ". <white>" + ParticleCompat.name(e.particle).toLowerCase(Locale.ROOT)
                                + " <gray>forma " + e.shape.es() + " x" + e.count + " r " + e.rx + "/" + e.ry + "/" + e.rz
                                + " vel " + e.speed + " y+" + e.yOffset + (e.extra == null ? "" : " extra " + esc(e.extra)));
                    }
                    return;
                }
                default -> {
                    msg(s, "<red>Acción desconocida. Usa add, preset, remove, clear o list.");
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/cwh help 2");
            return;
        }
        mgr.save();
    }

    // ---------- Movimiento ----------

    private void move(CommandSender s, String[] a) {
        if (a.length < 2) {
            msg(s, "<red>Uso: <white>/cwh move <add|remove|clear|list|types> <nombre> ...");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        if (action.equals("types") || action.equals("tipos")) {
            moveTypes(s);
            return;
        }
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/cwh move " + esc(action) + " <nombre> ...");
            return;
        }
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        try {
            switch (action) {
                case "add", "agregar" -> {
                    need(a, 4);
                    MoveType t = MoveType.parse(a[3]);
                    if (t == null) {
                        msg(s, "<red>Tipo desconocido. Mira <white>/cwh move types");
                        return;
                    }
                    Movement mv = new Movement(t);
                    if (a.length > 4) mv.speed = Double.parseDouble(a[4]);
                    if (a.length > 5) mv.amplitude = Double.parseDouble(a[5]);
                    h.movements.add(mv);
                    msg(s, "<green>Movimiento <white>" + t.es() + "<green> añadido.");
                    if (t == MoveType.PATH && h.waypoints.isEmpty()) {
                        msg(s, "<yellow>Define la ruta: ponte en un punto y usa <white>/cwh path add " + esc(h.name));
                    }
                }
                case "remove", "quitar" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[3]);
                    if (i < 1 || i > h.movements.size()) throw new IllegalArgumentException("idx");
                    h.movements.remove(i - 1);
                    msg(s, "<green>Movimiento eliminado.");
                }
                case "clear", "limpiar" -> {
                    h.movements.clear();
                    msg(s, "<green>Movimientos eliminados. El holograma vuelve a su sitio.");
                }
                case "list", "lista" -> {
                    if (h.movements.isEmpty()) {
                        msg(s, "<gray>Este holograma no tiene movimientos.");
                    }
                    int i = 1;
                    for (Movement mv : h.movements) {
                        raw(s, "<dark_gray> " + (i++) + ". <white>" + mv.type.es()
                                + " <gray>vel " + mv.speed + " amplitud " + mv.amplitude);
                    }
                    return;
                }
                default -> {
                    msg(s, "<red>Acción desconocida. Usa add, remove, clear, list o types.");
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/cwh help 2");
            return;
        }
        h.update();
        mgr.save();
    }

    private void path(CommandSender s, String[] a) {
        if (a.length < 3) {
            msg(s, "<red>Uso: <white>/cwh path <add|clear|list> <nombre>");
            return;
        }
        String action = a[1].toLowerCase(Locale.ROOT);
        Hologram h = mgr.get(a[2]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[2]));
            return;
        }
        switch (action) {
            case "add", "agregar" -> {
                if (!(s instanceof Player p)) {
                    msg(s, "<red>Solo jugadores.");
                    return;
                }
                double[] rel = {
                        p.getLocation().getX() - h.location.getX(),
                        p.getLocation().getY() - h.location.getY(),
                        p.getLocation().getZ() - h.location.getZ()};
                h.waypoints.add(rel);
                msg(s, "<green>Punto " + h.waypoints.size() + " añadido. Con el movimiento <white>ruta<green> el holograma lo recorrerá en orden y volverá al inicio.");
            }
            case "clear", "limpiar" -> {
                h.waypoints.clear();
                msg(s, "<green>Ruta borrada.");
            }
            case "list", "lista" -> {
                if (h.waypoints.isEmpty()) {
                    msg(s, "<gray>No hay puntos de ruta.");
                }
                int i = 1;
                for (double[] p : h.waypoints) {
                    raw(s, "<dark_gray> " + (i++) + ". <white>" + Math.round(p[0] * 10) / 10.0 + " "
                            + Math.round(p[1] * 10) / 10.0 + " " + Math.round(p[2] * 10) / 10.0);
                }
                return;
            }
            default -> {
                msg(s, "<red>Acción desconocida. Usa add, clear o list.");
                return;
            }
        }
        mgr.save();
    }

    // ---------- Edicion general ----------

    private void edit(CommandSender s, String sub, String[] a) {
        if (a.length < 2) {
            help(s, new String[0]);
            return;
        }
        Hologram h = mgr.get(a[1]);
        if (h == null) {
            msg(s, "<red>No existe el holograma <white>" + esc(a[1]) + "<red>. Usa <white>/cwh list");
            return;
        }
        try {
            switch (sub) {
                case "delete", "remove", "borrar" -> {
                    mgr.remove(h.name);
                    msg(s, "<green>Holograma <white>" + esc(h.name) + "<green> eliminado.");
                    return;
                }
                case "info" -> {
                    info(s, h);
                    return;
                }
                case "tp" -> {
                    if (!(s instanceof Player p)) {
                        msg(s, "<red>Solo jugadores.");
                        return;
                    }
                    p.teleport(h.location);
                    return;
                }
                case "movehere" -> {
                    if (!(s instanceof Player p)) {
                        msg(s, "<red>Solo jugadores.");
                        return;
                    }
                    mgr.move(h, p.getLocation());
                    mgr.save();
                    msg(s, "<green>Holograma movido a tu posición.");
                    return;
                }
                case "addline" -> {
                    need(a, 3);
                    h.lines.add(join(a, 2));
                }
                case "setline" -> {
                    need(a, 4);
                    int i = Integer.parseInt(a[2]);
                    if (i < 1 || i > h.lines.size()) throw new IllegalArgumentException("idx");
                    h.lines.set(i - 1, join(a, 3));
                }
                case "removeline" -> {
                    need(a, 3);
                    int i = Integer.parseInt(a[2]);
                    if (i < 1 || i > h.lines.size() || h.lines.size() <= 1) throw new IllegalArgumentException("idx");
                    h.lines.remove(i - 1);
                }
                case "scale" -> {
                    need(a, 3);
                    h.scale = clamp(Float.parseFloat(a[2]), 0.05f, 1000f);
                }
                case "viewrange" -> {
                    need(a, 3);
                    h.viewRange = clamp(Float.parseFloat(a[2]), 0.1f, 128f);
                }
                case "billboard" -> {
                    need(a, 3);
                    h.billboard = Display.Billboard.valueOf(a[2].toUpperCase(Locale.ROOT));
                }
                case "bg" -> {
                    need(a, 3);
                    h.bgArgb = parseBg(a[2]);
                }
                case "shadow" -> {
                    need(a, 3);
                    h.shadow = Boolean.parseBoolean(a[2]);
                }
                case "seethrough" -> {
                    need(a, 3);
                    h.seeThrough = Boolean.parseBoolean(a[2]);
                }
                case "align" -> {
                    need(a, 3);
                    h.alignment = TextDisplay.TextAlignment.valueOf(a[2].toUpperCase(Locale.ROOT));
                }
                case "linewidth" -> {
                    need(a, 3);
                    h.lineWidth = Math.max(1, Math.min(100000, Integer.parseInt(a[2])));
                }
                case "rotate" -> {
                    need(a, 4);
                    h.yaw = Float.parseFloat(a[2]);
                    h.pitch = Float.parseFloat(a[3]);
                }
                default -> {
                    help(s, new String[0]);
                    return;
                }
            }
        } catch (IllegalArgumentException ex) {
            msg(s, "<red>Valor o uso inválido. Escribe <white>/cwh help");
            return;
        }
        h.update();
        mgr.save();
        msg(s, "<green>Holograma actualizado.");
    }

    // ---------- Tab completion ----------

    @Override
    public List<String> onTabComplete(CommandSender s, Command c, String label, String[] a) {
        if (a.length == 1) return filter(SUBS, a[0]);
        String sub = a[0].toLowerCase(Locale.ROOT);

        if (sub.equals("effect") || sub.equals("efecto")) {
            if (a.length == 2) return filter(List.of("add", "preset", "remove", "clear", "list"), a[1]);
            if (a.length == 3) return filter(mgr.names(), a[2]);
            if (a.length == 4 && a[1].equalsIgnoreCase("add")) return filter(particleNames(), a[3]);
            if (a.length == 4 && a[1].equalsIgnoreCase("preset")) return filter(EffectPresets.names(), a[3]);
            if (a.length >= 5 && a[1].equalsIgnoreCase("add")) {
                String cur = a[a.length - 1];
                String low = cur.toLowerCase(Locale.ROOT);
                if (low.startsWith("shape=") || low.startsWith("forma=")) {
                    List<String> opts = new ArrayList<>();
                    for (String n : EffectShape.spanishNames()) opts.add("shape=" + n);
                    return filter(opts, cur);
                }
                return filter(EFFECT_KEYS, cur);
            }
            return List.of();
        }
        if (sub.equals("move") || sub.equals("mover") || sub.equals("movimiento")) {
            if (a.length == 2) return filter(List.of("add", "remove", "clear", "list", "types"), a[1]);
            if (a.length == 3 && !a[1].equalsIgnoreCase("types")) return filter(mgr.names(), a[2]);
            if (a.length == 4 && a[1].equalsIgnoreCase("add")) return filter(MoveType.spanishNames(), a[3]);
            return List.of();
        }
        if (sub.equals("path") || sub.equals("ruta")) {
            if (a.length == 2) return filter(List.of("add", "clear", "list"), a[1]);
            if (a.length == 3) return filter(mgr.names(), a[2]);
            return List.of();
        }
        if (a.length == 2) {
            if (sub.equals("create") || sub.equals("crear") || sub.equals("list")
                    || sub.equals("help") || sub.equals("particles") || sub.equals("shapes")
                    || sub.equals("presets") || sub.equals("reload")) {
                return List.of();
            }
            return filter(mgr.names(), a[1]);
        }
        if (a.length == 3) {
            return switch (sub) {
                case "billboard" -> filter(List.of("center", "fixed", "vertical", "horizontal"), a[2]);
                case "align" -> filter(List.of("center", "left", "right"), a[2]);
                case "shadow", "seethrough" -> filter(List.of("true", "false"), a[2]);
                case "bg" -> filter(List.of("none", "#000000", "#80000000"), a[2]);
                case "scale" -> filter(List.of("10", "30", "60", "100"), a[2]);
                case "viewrange" -> filter(List.of("8", "16", "32", "64"), a[2]);
                default -> List.of();
            };
        }
        return List.of();
    }
}
