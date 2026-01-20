package dev.xqedii.xqediicore.utils;

import com.hypixel.hytale.server.core.Message;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinkUtil {

    private static final Pattern URL_PATTERN = Pattern.compile(
            "((https?://)|(www\\.))[-a-zA-Z0-9+&@#/%?=~_|!:,.;]*[-a-zA-Z0-9+&@#/%=~_|]",
            Pattern.CASE_INSENSITIVE
    );

    public static Message parseWithLinks(String text) {
        if (text == null || text.isEmpty()) {
            return Message.raw("");
        }

        List<Message> parts = new ArrayList<>();
        Matcher matcher = URL_PATTERN.matcher(text);
        int lastIndex = 0;

        while (matcher.find()) {
            int start = matcher.start();
            int end = matcher.end();

            if (start > lastIndex) {
                String before = text.substring(lastIndex, start);
                parts.add(ColorUtil.colorize(before));
            }

            String urlString = text.substring(start, end);

            String targetUrl = urlString;
            if (urlString.startsWith("www.")) {
                targetUrl = "https://" + urlString;
            } else if (!urlString.startsWith("http")) {
                targetUrl = "https://" + urlString;
            }

            parts.add(ColorUtil.colorize(urlString).link(targetUrl));

            lastIndex = end;
        }

        if (lastIndex < text.length()) {
            String remainder = text.substring(lastIndex);
            parts.add(ColorUtil.colorize(remainder));
        }

        return Message.join(parts.toArray(new Message[0]));
    }
}