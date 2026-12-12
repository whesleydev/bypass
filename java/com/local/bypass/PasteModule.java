package com.local.bypass;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Site de paste nao e gate: o link do destino esta escrito no texto. */
final class PasteModule implements Module {

    private static final Pattern LINK = Pattern.compile("https?://[^\\s\"'<>)\\]]{6,300}");
    private static final int TIMEOUT_MS = 5000;

    private static final String[] GOOD = {
            "mediafire.com", "mega.nz", "mega.co.nz", "drive.google.com", "docs.google.com",
            "dropbox.com", "workupload.com", "github.com", "gitlab.com", "youtu.be",
            "youtube.com", "pixeldrain.com", "gofile.io", "1fichier.com", "sourceforge.net",
            "androidfilehost.com", "apkpure.com", "apkmirror.com", "uptodown.com",
            "mediafire", "anonfiles.com", "sendspace.com", "zippyshare.com", "megaup.net"
    };

    private static final String[] SKIP = {
            "google-analytics.com", "googletagmanager.com", "gstatic.com", "google.com",
            "clarity.ms", "cloudflareinsights.com", "cloudflare.com", "facebook.com",
            "twitter.com", "x.com", "discord.com", "discord.gg", "fonts.",
            "jsdelivr.net", "unpkg.com", "cdnjs.cloudflare.com", "sharethis.com",
            "trustpilot.com", "w3.org", "schema.org", "sentry.io", "hotjar.com",
            "wikipedia.org", "creativecommons.org", "mozilla.org", "apple.com"
    };

    @Override
    public String name() {
        return "paste";
    }

    @Override
    public boolean applies(String url) {
        return Registry.kind(url) == Registry.PASTE;
    }

    @Override
    public Report run(Module.Ctx ctx) throws Exception {
        long began = System.currentTimeMillis();
        String best = null;
        String raw = Registry.rawUrl(ctx.url);
        if (raw != null) {
            Http.Response response = Http.get(raw, null, TIMEOUT_MS);
            if (response != null && response.code < 400) {
                best = scan(response.body, ctx.url);
            }
        }
        if (best == null) {
            Http.Response response = Http.get(ctx.url, null, TIMEOUT_MS);
            if (response != null && response.code < 400) {
                best = scan(response.body, ctx.url);
            }
        }
        if (best == null) {
            return null;
        }
        List<String> chain = new ArrayList<>();
        chain.add(ctx.url);
        chain.add(best);
        return Report.hit(name(), best, chain, System.currentTimeMillis() - began);
    }

    private static String scan(String body, String pageUrl) {
        if (body == null || body.isEmpty()) {
            return null;
        }
        String host = hostOf(pageUrl);
        String best = null;
        Matcher matcher = LINK.matcher(body);
        while (matcher.find()) {
            String candidate = clean(matcher.group());
            if (candidate == null) {
                continue;
            }
            String candidateHost = hostOf(candidate);
            if (candidateHost.isEmpty() || candidateHost.equals(host)) {
                continue;
            }
            if (skip(candidateHost)) {
                continue;
            }
            if (good(candidateHost)) {
                return candidate;
            }
            if (best == null) {
                best = candidate;
            }
        }
        return best;
    }

    private static String clean(String value) {
        String text = value;
        while (text.length() > 0 && ".,;:)]}'\"".indexOf(text.charAt(text.length() - 1)) >= 0) {
            text = text.substring(0, text.length() - 1);
        }
        String low = text.toLowerCase(Locale.ROOT);
        if (low.endsWith(".js") || low.endsWith(".css") || low.endsWith(".png")
                || low.endsWith(".jpg") || low.endsWith(".svg") || low.endsWith(".woff2")) {
            return null;
        }
        if (low.contains("/cdn-cgi/") || low.contains("/collect")) {
            return null;
        }
        return text.length() > 10 ? text : null;
    }

    private static boolean good(String host) {
        for (String item : GOOD) {
            if (host.equals(item) || host.endsWith("." + item) || host.contains(item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean skip(String host) {
        for (String item : SKIP) {
            if (host.equals(item) || host.endsWith("." + item) || host.contains(item)) {
                return true;
            }
        }
        return false;
    }

    private static String hostOf(String url) {
        try {
            String host = new java.net.URL(url).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (Exception exc) {
            return "";
        }
    }
}
