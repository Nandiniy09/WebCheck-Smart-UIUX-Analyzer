package com.webcheck;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.parser.Tag;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;

@Service
public class WebsiteSourceFetcher {
    private static final int MAX_ASSETS = 8;
    private static final int MAX_BYTES = 700_000;

    public String fetch(String input) throws Exception {
        URI uri = validatePublicUrl(input);
        String normalized = uri.toASCIIString();
        Connection.Response response = Jsoup.connect(normalized)
                .userAgent("WebCheck-Student-Analyzer/1.0")
                .timeout(8000).maxBodySize(MAX_BYTES)
                .followRedirects(false).ignoreHttpErrors(false).execute();
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IllegalArgumentException("The website returned HTTP " + response.statusCode() + ". Try a public page URL that opens without login.");
        }
        Document doc = response.parse();
        if (doc.head() == null) doc.prependElement("head");
        doc.select("base").remove();
        doc.head().prependElement("base").attr("href", normalized);
        String host = uri.getHost().toLowerCase();
        int[] fetched = {0};
        for (Element link : new ArrayList<>(doc.select("link[rel~=(?i)stylesheet][href]"))) {
            if (fetched[0] >= MAX_ASSETS) break;
            String asset = link.absUrl("href");
            if (!sameHost(asset, host)) continue;
            String css = fetchAsset(asset, host);
            if (css != null) {
                Element style = new Element(Tag.valueOf("style"), "");
                style.appendChild(new TextNode("\n/* Imported stylesheet: " + asset + " */\n" + css + "\n"));
                link.replaceWith(style); fetched[0]++;
            }
        }
        for (Element script : new ArrayList<>(doc.select("script[src]"))) {
            if (fetched[0] >= MAX_ASSETS) break;
            String asset = script.absUrl("src");
            if (!sameHost(asset, host)) continue;
            String js = fetchAsset(asset, host);
            if (js != null) {
                Element inline = new Element(Tag.valueOf("script"), "");
                inline.attr("data-imported-from", asset);
                inline.appendChild(new TextNode("\n/* Imported script: " + asset + " */\n" + js + "\n"));
                script.replaceWith(inline); fetched[0]++;
            }
        }
        doc.outputSettings().prettyPrint(true).charset("UTF-8");
        return "<!-- Imported from " + normalized + ". This is public front-end code only; site-specific assets may be skipped. -->\n" + doc.outerHtml();
    }

    private String fetchAsset(String address, String originalHost) {
        try {
            URI uri = validatePublicUrl(address);
            if (!uri.getHost().equalsIgnoreCase(originalHost)) return null;
            Connection.Response response = Jsoup.connect(uri.toASCIIString())
                    .userAgent("WebCheck-Student-Analyzer/1.0").timeout(5000)
                    .maxBodySize(250_000).followRedirects(false).ignoreHttpErrors(true).ignoreContentType(true).execute();
            if (response.statusCode() < 200 || response.statusCode() >= 300) return null;
            return response.body();
        } catch (Exception ignored) { return null; }
    }

    private boolean sameHost(String address, String host) {
        try { return !address.isBlank() && validatePublicUrl(address).getHost().equalsIgnoreCase(host); }
        catch (Exception e) { return false; }
    }

    private URI validatePublicUrl(String value) throws Exception {
        if (value == null || value.isBlank()) throw new IllegalArgumentException("Enter a public website URL, such as https://example.com.");
        URI uri;
        try { uri = URI.create(value.trim()); } catch (Exception e) { throw new IllegalArgumentException("That URL is not valid."); }
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) || host == null || uri.getUserInfo() != null) {
            throw new IllegalArgumentException("Use a complete public http:// or https:// URL.");
        }
        String h = host.toLowerCase();
        if (h.equals("localhost") || h.endsWith(".localhost") || h.endsWith(".local")) throw new IllegalArgumentException("Local/private network URLs are not allowed.");
        for (InetAddress address : InetAddress.getAllByName(host)) {
            if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress() || address.isSiteLocalAddress() || address.isMulticastAddress()) {
                throw new IllegalArgumentException("Local/private network URLs are not allowed.");
            }
        }
        return uri;
    }
}
