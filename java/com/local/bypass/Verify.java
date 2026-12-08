package com.local.bypass;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Confere o candidato antes de entregar: segue redirect, corta anuncio, gate e
 * pagina de erro. Um destino bom responde 200 e nao pede captcha.
 */
final class Verify {

    private static final String[] GOOD = {
            "mediafire.com", "mega.nz", "mega.co.nz", "drive.google.com", "docs.google.com",
            "dropbox.com", "workupload.com", "github.com", "gitlab.com", "youtu.be",
            "youtube.com", "pixeldrain.com", "gofile.io", "1fichier.com", "sourceforge.net",
            "androidfilehost.com", "apkpure.com", "apkmirror.com", "uptodown.com",
            "play.google.com", "megaup.net", "anonfiles.com", "sendspace.com", "zippyshare.com"
    };

    private static final String[] AD = {
            "doubleclick.net", "googlesyndication.com", "adservice.google.com", "taboola.com",
            "outbrain.com", "propellerads.com", "popads.net", "adsterra.com", "clickadu.com",
            "hilltopads.net", "monetag.com", "onclck.com", "zedo.com", "revcontent.com",
            "mgid.com", "adcash.com", "exoclick.com", "juicyads.com", "popcash.net",
            "clickaine.com", "admaven.com", "profitablecpmrate.com", "a-ads.com",
            "bitmedia.io", "cointraffic.io", "encurta.app", "minhab.io",
            "courtesydoubtless.com", "meulink.ai", "ent4.net", "passe.encurta.net",
            "rapidadexchange.com", "acecaptcha.com"
    };

    private static final String[] GATE = {
            "javascript is required", "complete the steps", "just a moment",
            "verifying you are human", "cf-turnstile", "h-captcha", "adcopy",
            "marque a caixa do captcha", "complete as etapas", "checking your browser",
            "enable javascript and cookies to continue", "ddos protection by"
    };

    private Verify() {
    }

    static Resolver.Result apply(Resolver.Result result) {
        if (result == null || !result.ok || result.url == null) {
            return result;
        }
        String host = host(result.url);
        if (good(host)) {
            return result;
        }
        if (ad(host)) {
            return reject(result, "anuncio");
        }
        Probe probe = probe(result.url);
        if (probe == null) {
            return result;
        }
        if (probe.code >= 400) {
            return reject(result, "http " + probe.code);
        }
        if (probe.gate) {
            return reject(result, "gate nao resolvido");
        }
        if (probe.finalUrl != null && !probe.finalUrl.equals(result.url)) {
            List<String> chain = new ArrayList<>();
            if (result.chain != null) {
                chain.addAll(result.chain);
            }
            chain.add(probe.finalUrl);
            return new Resolver.Result(true, probe.finalUrl, null, chain, result.millis);
        }
        return result;
    }

    private static Resolver.Result reject(Resolver.Result result, String why) {
        return new Resolver.Result(false, result.url, "descartado: " + why,
                result.chain, result.millis);
    }

    private static final class Probe {
        final int code;
        final String finalUrl;
        final boolean gate;

        Probe(int code, String finalUrl, boolean gate) {
            this.code = code;
            this.finalUrl = finalUrl;
            this.gate = gate;
        }
    }

    private static Probe probe(String url) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(url).openConnection();
            connection.setInstanceFollowRedirects(true);
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", Resolver.UA_MOBILE);
            connection.setRequestProperty("Accept", "text/html,application/octet-stream,*/*");
            int code = connection.getResponseCode();
            String type = String.valueOf(connection.getContentType()).toLowerCase(Locale.ROOT);
            boolean html = type.contains("html");
            boolean gate = false;
            if (html) {
                InputStream stream = code >= 400 ? connection.getErrorStream() : connection.getInputStream();
                String body = read(stream).toLowerCase(Locale.ROOT);
                for (String marker : GATE) {
                    if (body.contains(marker)) {
                        gate = true;
                        break;
                    }
                }
            }
            return new Probe(code, connection.getURL().toString(), gate);
        } catch (Exception exc) {
            return null;
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    private static String read(InputStream stream) {
        if (stream == null) {
            return "";
        }
        try {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream();
            byte[] chunk = new byte[4096];
            int total = 0;
            int count;
            while ((count = stream.read(chunk)) > 0) {
                buffer.write(chunk, 0, count);
                total += count;
                if (total > 24_000) {
                    break;
                }
            }
            return buffer.toString("UTF-8");
        } catch (Exception exc) {
            return "";
        } finally {
            try {
                stream.close();
            } catch (Exception ignored) {
                // ja fechado
            }
        }
    }

    private static boolean good(String host) {
        for (String item : GOOD) {
            if (host.equals(item) || host.endsWith("." + item)) {
                return true;
            }
        }
        return false;
    }

    private static boolean ad(String host) {
        for (String item : AD) {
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
}
