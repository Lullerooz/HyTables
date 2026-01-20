package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.Message;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nonnull;

public final class ColorUtil {

    private static final Pattern GRADIENT_PATTERN = Pattern.compile("<gradient:((?:#[A-Fa-f0-9]{6}:?)+)>(.*?)</gradient>");
    private static final Pattern FORMAT_PATTERN = Pattern.compile("<#([A-Fa-f0-9]{6})>|&#([A-Fa-f0-9]{6})|&([0-9a-fk-orA-FK-OR])");

    private ColorUtil() {}

    @Nonnull
    public static Message colorize(@Nonnull String text) {
        if (text == null || text.isEmpty()) return Message.raw("");

        text = processGradients(text);

        List<Message> components = new ArrayList<>();
        Matcher matcher = FORMAT_PATTERN.matcher(text);

        int lastIndex = 0;

        String currentColor = null;
        boolean bold = false;
        boolean italic = false;
        boolean monospace = false;

        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();

            if (start > lastIndex) {
                String segment = text.substring(lastIndex, start);
                components.add(createMessage(segment, currentColor, bold, italic, monospace));
            }

            String bracketHex = matcher.group(1);
            String legacyHex = matcher.group(2);
            String codeGroup = matcher.group(3);

            if (bracketHex != null) {
                currentColor = "#" + bracketHex;
                bold = false; italic = false; monospace = false;
            }
            else if (legacyHex != null) {
                currentColor = "#" + legacyHex;
                bold = false; italic = false; monospace = false;
            }
            else if (codeGroup != null) {
                char code = codeGroup.toLowerCase().charAt(0);
                switch (code) {
                    case '0': currentColor = "#000000"; break;
                    case '1': currentColor = "#0000AA"; break;
                    case '2': currentColor = "#00AA00"; break;
                    case '3': currentColor = "#00AAAA"; break;
                    case '4': currentColor = "#AA0000"; break;
                    case '5': currentColor = "#AA00AA"; break;
                    case '6': currentColor = "#FFAA00"; break;
                    case '7': currentColor = "#AAAAAA"; break;
                    case '8': currentColor = "#555555"; break;
                    case '9': currentColor = "#5555FF"; break;
                    case 'a': currentColor = "#55FF55"; break;
                    case 'b': currentColor = "#55FFFF"; break;
                    case 'c': currentColor = "#FF5555"; break;
                    case 'd': currentColor = "#FF55FF"; break;
                    case 'e': currentColor = "#FFFF55"; break;
                    case 'f': currentColor = "#FFFFFF"; break;

                    case 'l': bold = true; break;
                    case 'o': italic = true; break;
                    case 'm': monospace = true; break;
                    case 'r':
                        currentColor = null;
                        bold = false; italic = false; monospace = false;
                        break;
                }

                if ("0123456789abcdef".indexOf(code) != -1) {
                    bold = false; italic = false; monospace = false;
                }
            }
            lastIndex = end;
        }

        if (lastIndex < text.length()) {
            String segment = text.substring(lastIndex);
            components.add(createMessage(segment, currentColor, bold, italic, monospace));
        }

        if (components.isEmpty()) return Message.raw("");

        return Message.join(components.toArray(new Message[0]));
    }

    private static String processGradients(String text) {
        Matcher matcher = GRADIENT_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String colorsPart = matcher.group(1);
            String content = matcher.group(2);

            String[] hexColors = colorsPart.split(":");
            if (hexColors.length < 2) {
                continue;
            }

            List<Color> colors = new ArrayList<>();
            for (String hex : hexColors) {
                try {
                    colors.add(Color.decode(hex));
                } catch (NumberFormatException ignored) {}
            }

            if (colors.size() < 2) {
                matcher.appendReplacement(sb, content);
                continue;
            }

            StringBuilder gradientBuilder = new StringBuilder();
            char[] chars = content.toCharArray();
            int length = chars.length;

            for (int i = 0; i < length; i++) {
                float ratio = (float) i / (float) (length - 1);
                if (length == 1) ratio = 0;

                Color c1 = colors.get(0);
                Color c2 = colors.get(1);

                if (colors.size() > 2) {
                    float segmentSize = 1.0f / (colors.size() - 1);
                    int segmentIndex = (int) (ratio / segmentSize);
                    if (segmentIndex >= colors.size() - 1) segmentIndex = colors.size() - 2;

                    c1 = colors.get(segmentIndex);
                    c2 = colors.get(segmentIndex + 1);

                    float segmentStart = segmentIndex * segmentSize;
                    float segmentRatio = (ratio - segmentStart) / segmentSize;
                    ratio = segmentRatio;
                }

                int r = (int) (c1.getRed() + ratio * (c2.getRed() - c1.getRed()));
                int g = (int) (c1.getGreen() + ratio * (c2.getGreen() - c1.getGreen()));
                int b = (int) (c1.getBlue() + ratio * (c2.getBlue() - c1.getBlue()));

                String hex = String.format("<#%02x%02x%02x>", r, g, b);
                gradientBuilder.append(hex).append(chars[i]);
            }

            matcher.appendReplacement(sb, gradientBuilder.toString());
        }
        matcher.appendTail(sb);
        return sb.toString();
    }

    private static Message createMessage(String text, String color, boolean bold, boolean italic, boolean monospace) {
        Message msg = Message.raw(text);
        if (color != null) msg = msg.color(color);
        if (bold) msg = msg.bold(true);
        if (italic) msg = msg.italic(true);
        if (monospace) msg = msg.monospace(true);
        return msg;
    }

    public static String stripColor(String message) {
        if (message == null) return "";
        return message.replaceAll("(?i)[&§][0-9A-FK-OR]", "")
                .replaceAll("(?i)[&§]#([A-Fa-f0-9]{6})", "")
                .replaceAll("(?i)<#([A-Fa-f0-9]{6})>", "")
                .replaceAll("(?i)<gradient:.*?>|</gradient>", "");
    }

    public static String toLegacyString(@Nonnull String text) {
        if (text == null || text.isEmpty()) return "";

        text = processGradients(text);

        text = text.replaceAll("<#([A-Fa-f0-9]{6})>", "§#$1");

        text = text.replaceAll("&#([A-Fa-f0-9]{6})", "§#$1");

        text = text.replaceAll("&([0-9a-fk-orA-FK-OR])", "§$1");

        return text;
    }
}