package com.local.bypass;

import java.net.URL;
import java.util.Locale;

/** Classifica o host antes de gastar requisicao no lugar errado. */
final class Registry {

    static final int UNKNOWN = 0;
    static final int PASTE = 1;
    static final int SHORT = 2;

    private static final String[] PASTE_HOSTS = {
            "pastebin.com", "rentry.co", "rentry.org", "rentry.xyz", "telegra.ph", "graph.org",
            "justpaste.it", "jpst.it", "controlc.com", "hastebin.skyra.pw", "hastebin.de",
            "gist.github.com", "pastelua.com", "pastelink.net", "pastesite.net",
            "paste.work.ink", "paste.to", "razpaste.com", "paster.so", "paste-drop.com",
            "n0paste.eu", "pastefy.app", "pasteory.com", "pasteva.com", "pasteview.com",
            "thpaste.com", "gopaste.link", "getpaste.link", "pastehill.com", "spacebin.in",
            "pastecanyon.com", "freepaste.link", "justetext.com", "pastetoday.com",
            "pastemega.com", "expaste.com", "pastemake.online", "pastezone.site",
            "pastemode.com", "paskyk.com", "mypastelink.com", "pasteso.com",
            "goldpaster.pro", "pasteflash.com", "anotepad.com", "leaked.tools",
            "leakutopia.click", "leakslinks.com", "justpaster.lol", "pastebin.pl",
            "paste.rs", "dpaste.org", "0x0.st", "termbin.com", "paste.ee"
    };

    private static final String[] SHORT_HOSTS = {
            "tinyurl.com", "bit.ly", "is.gd", "v.gd", "rebrand.ly", "spoo.me",
            "tinylink.onl", "up-to-down.net", "rinku.pro", "bestnsfw.site",
            "directlinker.com", "leaksbb.com", "pasterlink.com", "empebau.eu"
    };

    private Registry() {
    }

    static int kind(String url) {
        String host = host(url);
        if (host.isEmpty()) {
            return UNKNOWN;
        }
        if (matches(host, PASTE_HOSTS)) {
            return PASTE;
        }
        if (matches(host, SHORT_HOSTS)) {
            return SHORT;
        }
        return UNKNOWN;
    }

    /** Endereco cru do paste, quando o site tem um. */
    static String rawUrl(String url) {
        String host = host(url);
        String id = lastSegment(url);
        if (id.isEmpty()) {
            return null;
        }
        if (host.endsWith("pastebin.com")) {
            return "https://pastebin.com/raw/" + id;
        }
        if (host.endsWith("rentry.co") || host.endsWith("rentry.org") || host.endsWith("rentry.xyz")) {
            return "https://" + host + "/" + id + "/raw";
        }
        if (host.contains("hastebin")) {
            return "https://" + host + "/raw/" + id;
        }
        if (host.endsWith("pastefy.app")) {
            return "https://" + host + "/api/v1/paste/" + id + "/raw";
        }
        return null;
    }

    private static boolean matches(String host, String[] list) {
        for (String item : list) {
            if (host.equals(item) || host.endsWith("." + item)) {
                return true;
            }
        }
        return false;
    }

    private static String host(String url) {
        try {
            String host = new URL(url).getHost();
            return host == null ? "" : host.toLowerCase(Locale.ROOT);
        } catch (Exception exc) {
            return "";
        }
    }

    private static String lastSegment(String url) {
        try {
            String path = new URL(url).getPath();
            if (path == null) {
                return "";
            }
            while (path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            int cut = path.lastIndexOf('/');
            String last = cut < 0 ? path : path.substring(cut + 1);
            return last.replaceAll("[^A-Za-z0-9._-]", "");
        } catch (Exception exc) {
            return "";
        }
    }
}
