package phone;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

final class PhoneScreen extends Screen {
    private static final String[] APPS = {"YouTube", "Browser", "Music", "Maps", "Wiki", "Messages",
            "Camera", "Notes", "Calculator", "Clock", "Compass", "Weather", "Discord", "Games", "Games 2", "Chess",
            "Phone", "Contacts", "Gallery", "Files", "Calendar", "Timer", "Settings", "Email", "Store"};
    private static final int[] COLORS = {0xFFE11D48, 0xFF2563EB, 0xFFDB2777, 0xFF16A34A, 0xFF65A30D, 0xFF0891B2,
            0xFF52525B, 0xFFCA8A04, 0xFFEA580C, 0xFF7C3AED, 0xFFDC2626, 0xFF0284C7,
            0xFF5865F2, 0xFF9333EA, 0xFFC026D3, 0xFF78716C,
            0xFF22C55E, 0xFFF97316, 0xFFEC4899, 0xFFEAB308, 0xFF3B82F6, 0xFF6366F1, 0xFF64748B, 0xFFEF4444, 0xFF14B8A6};
    private static final Map<String, String> SITES = Map.of("YouTube", "https://www.youtube.com",
            "Browser", "https://www.google.com", "Music", "https://music.youtube.com",
            "Maps", "https://www.openstreetmap.org", "Wiki", "https://minecraft.wiki",
            "Games", "https://poki.com", "Games 2", "https://www.crazygames.com", "Chess", "https://lichess.org",
            "Store", "https://modrinth.com/mods");
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pocketphone-notes.txt");
    private static String app = "Home", bar = "", chat = "", sum = "", result = "", notes = load();
    private static boolean barFocused;
    private static String dial = "", mins = "";
    private static int page, wall;
    private static final int[] WALLS = {0xFF111118, 0xFF0F2A4A, 0xFF2A0F3F, 0xFF0F3328};
    private int left, top, w, h;

    PhoneScreen() { super(Component.literal("Phone")); }

    private static String load() {
        try { return Files.readString(FILE); } catch (IOException e) { return ""; }
    }

    @Override public void removed() {
        try { Files.writeString(FILE, notes); } catch (IOException e) { e.printStackTrace(); }
    }

    @Override public boolean isPauseScreen() { return false; }

    private boolean web() { return SITES.containsKey(app); }

    private double scale() { return Minecraft.getInstance().getWindow().getGuiScale(); }

    private void layout() {
        w = web() ? width - 30 : 176;
        h = web() ? height - 20 : Math.min(240, height - 10);
        left = (width - w) / 2;
        top = (height - h) / 2;
    }

    private void text(GuiGraphics g, String s, int x, int y) {
        g.drawString(font, s, left + x, top + y, 0xFFFFFFFF);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float delta) {
        layout();
        round(g, left - 3, top - 3, left + w + 3, top + h + 3, 0xFF9CA3AF);
        round(g, left, top, left + w, top + h, WALLS[wall]);
        if (web()) {
            text(g, "Home", 6, 7);
            text(g, "<", 40, 7);
            text(g, ">", 56, 7);
            text(g, "R", 72, 7);
            text(g, "X", 88, 7);
            g.fill(left + 100, top + 3, left + w - 4, top + 18, barFocused ? 0xFF3B3B55 : 0xFF25252F);
            text(g, barFocused ? bar + "_" : "Click here to search or type a website", 104, 7);
            GpuTextureView view = Web.frame((int) ((w - 8) * scale()), (int) ((h - 24) * scale()));
            if (view != null)
                g.blit(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR),
                        left + 4, top + 20, left + w - 4, top + h - 4, 0f, 1f, 0f, 1f);
            else
                text(g, Web.error != null ? "Error: " + Web.error : "Loading (first time downloads the browser)...", 8, 30);
            return;
        }
        text(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")), 8, 6);
        text(g, "100%", w - 32, 6);
        g.fill(left + w / 2 - 3, top + 5, left + w / 2 + 3, top + 11, 0xFF000000);
        if (app.equals("Home")) {
            for (int i = page * 16; i < Math.min(APPS.length, page * 16 + 16); i++) {
                int x = left + 10 + (i % 4) * 42, y = top + 20 + (i % 16 / 4) * 52;
                round(g, x, y, x + 30, y + 30, COLORS[i]);
                g.drawCenteredString(font, APPS[i].substring(0, 1), x + 15, y + 11, 0xFFFFFFFF);
                g.pose().pushMatrix();
                g.pose().translate(x + 15, y + 34);
                g.pose().scale(0.75f, 0.75f);
                g.drawCenteredString(font, APPS[i], 0, 0, 0xFFFFFFFF);
                g.pose().popMatrix();
            }
            g.drawCenteredString(font, "Page " + (page + 1) + "/2  >", left + w / 2, top + h - 11, 0xFFFFFFFF);
            return;
        }
        text(g, app, 8, 24);
        if (app.equals("Calendar")) calendar(g);
        var mc = Minecraft.getInstance();
        String body = switch (app) {
            case "Messages" -> "Type and press Enter to send to chat:\n\n" + chat + "_";
            case "Notes" -> notes + "_";
            case "Calculator" -> "Type a sum, press Enter\n\n" + sum + "_\n\n" + result;
            case "Clock" -> {
                long t = (mc.level.getDayTime() + 6000) % 24000;
                yield "Real time: " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"))
                        + "\n\nGame time: " + String.format("%02d:%02d", t / 1000, t % 1000 * 60 / 1000);
            }
            case "Compass" -> "X: " + mc.player.getBlockX() + "\nY: " + mc.player.getBlockY() + "\nZ: "
                    + mc.player.getBlockZ() + "\n\nFacing " + mc.player.getDirection().getName();
            case "Weather" -> mc.level.isThundering() ? "Thunderstorm" : mc.level.isRaining() ? "Rain" : "Clear sky";
            case "Phone" -> "Type a player name, press Enter to ring them:\n\n" + dial + "_";
            case "Contacts" -> "Players online:\n" + mc.player.connection.getOnlinePlayers().stream()
                    .map(p -> p.getProfile().name()).collect(java.util.stream.Collectors.joining("\n"));
            case "Timer" -> {
                long s = Math.max(0, (Phone.alarm - System.currentTimeMillis()) / 1000);
                yield "Type minutes, press Enter\n\n" + mins + "_\n\n"
                        + (Phone.alarm > 0 ? String.format("%d:%02d left", s / 60, s % 60) : "");
            }
            case "Settings" -> "Press Enter to change the wallpaper.\n\nTo change the H key: Options > Controls";
            default -> "";
        };
        var lines = font.split(Component.literal(body), w - 16);
        int room = (h - 60) / 10;
        for (int i = Math.max(0, lines.size() - room), y = top + 40; i < lines.size(); i++, y += 10)
            g.drawString(font, lines.get(i), left + 8, y, 0xFFFFFFFF);
        g.drawCenteredString(font, "<      O", left + w / 2, top + h - 13, 0xFFFFFFFF);
    }

    // Discord opens in the normal browser, so the login never touches the in-game one
    private static void openOutside(String url) {
        String os = System.getProperty("os.name").toLowerCase();
        String[] cmd = os.contains("win") ? new String[]{"rundll32", "url.dll,FileProtocolHandler", url}
                : new String[]{os.contains("mac") ? "open" : "xdg-open", url};
        try { new ProcessBuilder(cmd).start(); } catch (IOException e) { e.printStackTrace(); }
    }

    private static void round(GuiGraphics g, int x1, int y1, int x2, int y2, int c) {
        g.fill(x1 + 4, y1, x2 - 4, y2, c);
        g.fill(x1, y1 + 4, x2, y2 - 4, c);
        g.fill(x1 + 2, y1 + 1, x2 - 2, y2 - 1, c);
        g.fill(x1 + 1, y1 + 2, x2 - 1, y2 - 2, c);
    }

    private void calendar(GuiGraphics g) {
        var d = java.time.LocalDate.now();
        text(g, d.getMonth() + " " + d.getYear(), 14, 40);
        int first = d.withDayOfMonth(1).getDayOfWeek().getValue() - 1;
        for (int i = 1; i <= d.lengthOfMonth(); i++) {
            int cell = first + i - 1;
            g.drawString(font, "" + i, left + 14 + (cell % 7) * 22, top + 56 + (cell / 7) * 16,
                    i == d.getDayOfMonth() ? 0xFFFFD60A : 0xFFFFFFFF);
        }
    }

    private void go(String next) {
        if (next.equals("Discord") || next.equals("Email")) {
            openOutside(next.equals("Discord") ? "https://discord.com/app" : "https://mail.google.com");
            return;
        }
        if (next.equals("Gallery") || next.equals("Files")) {
            var dir = Minecraft.getInstance().gameDirectory.toPath();
            if (next.equals("Gallery")) dir = dir.resolve("screenshots");
            dir.toFile().mkdirs();
            openOutside(dir.toUri().toString());
            return;
        }
        app = next;
        bar = "";
        barFocused = false;
        if (web()) Web.open(SITES.get(app));
        if (app.equals("Camera")) {
            app = "Home";
            Phone.photoTimer = 10;
            onClose();
        }
    }

    private MouseButtonEvent local(MouseButtonEvent e) {
        return new MouseButtonEvent((e.x() - left - 4) * scale(), (e.y() - top - 20) * scale(), e.buttonInfo());
    }

    @Override public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        layout();
        double x = e.x() - left, y = e.y() - top;
        if (app.equals("Home")) {
            for (int i = page * 16; i < Math.min(APPS.length, page * 16 + 16); i++) {
                int ix = 10 + (i % 4) * 42, iy = 20 + (i % 16 / 4) * 52;
                if (x >= ix && x < ix + 30 && y >= iy && y < iy + 42) { go(APPS[i]); break; }
            }
            if (y > h - 18) page = 1 - page;
        } else if (web()) {
            barFocused = y < 20 && x >= 100;
            if (y >= 20) {
                MouseButtonEvent l = local(e);
                Web.input(".*mouse.*(click|press).*", l, l.x(), l.y(), l.button());
            } else if (x < 36) go("Home");
            else if (x < 52) Web.nav("goBack");
            else if (x < 68) Web.nav("goForward");
            else if (x < 84) Web.nav("reload");
            else if (x < 100) { Web.stop(); go("Home"); }
        } else if (y > h - 18) go("Home");
        return true;
    }

    @Override public boolean mouseReleased(MouseButtonEvent e) {
        if (web()) {
            MouseButtonEvent l = local(e);
            Web.input(".*mouse.*release.*", l, l.x(), l.y(), l.button());
        }
        return true;
    }

    @Override public void mouseMoved(double x, double y) {
        if (web()) Web.input(".*mouse.*move.*", null, (x - left - 4) * scale(), (y - top - 20) * scale());
    }

    @Override public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (app.equals("Home")) page = sy < 0 ? 1 : 0;
        if (web()) Web.input(".*(scroll|wheel).*", null, (x - left - 4) * scale(), (y - top - 20) * scale(), sy, 0);
        return true;
    }

    private static String cut(String s) { return s.isEmpty() ? s : s.substring(0, s.length() - 1); }

    @Override public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            if (app.equals("Home")) onClose(); else go("Home");
            return true;
        }
        if (web() && !barFocused) {
            Web.input(".*key.*press.*", e, key, e.scancode(), e.modifiers());
            return true;
        }
        boolean enter = key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
        boolean back = key == GLFW.GLFW_KEY_BACKSPACE;
        if (web()) {
            if (back) bar = cut(bar);
            if (enter && !bar.isBlank()) search();
        } else if (app.equals("Notes")) {
            if (back) notes = cut(notes);
            if (enter) notes += "\n";
        } else if (app.equals("Messages")) {
            if (back) chat = cut(chat);
            if (enter && !chat.isBlank()) {
                var net = Minecraft.getInstance().player.connection;
                if (chat.startsWith("/")) net.sendCommand(chat.substring(1)); else net.sendChat(chat);
                chat = "";
            }
        } else if (app.equals("Phone")) {
            if (back) dial = cut(dial);
            if (enter && !dial.isBlank()) {
                Minecraft.getInstance().player.connection.sendCommand("msg " + dial + " Ring ring! I am calling you.");
                dial = "";
            }
        } else if (app.equals("Timer")) {
            if (back) mins = cut(mins);
            if (enter && !mins.isEmpty()) {
                Phone.alarm = System.currentTimeMillis() + Long.parseLong(mins) * 60000;
                mins = "";
            }
        } else if (app.equals("Settings")) {
            if (enter) wall = (wall + 1) % WALLS.length;
        } else if (app.equals("Calculator")) {
            if (back) sum = cut(sum);
            if (enter) {
                try { result = "= " + calc(sum); } catch (NumberFormatException ex) { result = "Error"; }
            }
        }
        return true;
    }

    @Override public boolean keyReleased(KeyEvent e) {
        if (web() && !barFocused) Web.input(".*key.*release.*", e, e.key(), e.scancode(), e.modifiers());
        return true;
    }

    @Override public boolean charTyped(CharacterEvent e) {
        String c = Character.toString(e.codepoint());
        if (web() && !barFocused) Web.input(".*(char|keytyp).*", e, e.codepoint(), 0);
        else if (web()) bar += c;
        else if (app.equals("Notes")) notes += c;
        else if (app.equals("Messages") && chat.length() < 250) chat += c;
        else if (app.equals("Calculator") && "0123456789.+-*/ ".contains(c)) sum += c;
        else if (app.equals("Phone") && dial.length() < 16 && !c.equals(" ")) dial += c;
        else if (app.equals("Timer") && mins.length() < 4 && "0123456789".contains(c)) mins += c;
        return true;
    }

    private void search() {
        String q = URLEncoder.encode(bar, StandardCharsets.UTF_8);
        if (bar.contains(".") && !bar.contains(" ")) Web.open(bar.contains("://") ? bar : "https://" + bar);
        else Web.open((app.equals("YouTube") ? "https://www.youtube.com/results?search_query="
                : "https://www.google.com/search?q=") + q);
        bar = "";
        barFocused = false;
    }

    private static double calc(String s) {
        double total = 0;
        for (String term : s.replace(" ", "").replaceAll("(?<=[0-9.])-", "+-").split("\\+", -1)) {
            double v = 1;
            char op = '*';
            for (String t : term.split("(?<=[*/])|(?=[*/])")) {
                if (t.equals("*") || t.equals("/")) op = t.charAt(0);
                else v = op == '*' ? v * Double.parseDouble(t) : v / Double.parseDouble(t);
            }
            total += v;
        }
        return total;
    }
}
