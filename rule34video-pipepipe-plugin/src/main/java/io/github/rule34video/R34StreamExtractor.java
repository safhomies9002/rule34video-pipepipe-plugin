package io.github.rule34video;

import com.grack.nanojson.JsonArray;
import com.grack.nanojson.JsonObject;
import com.grack.nanojson.JsonParser;
import com.grack.nanojson.JsonParserException;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.Image;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.stream.AudioStream;
import org.schabi.newpipe.extractor.stream.Description;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** A rule34video.com video page (a KVS site with progressive MP4 streams in flashvars). */
final class R34StreamExtractor extends StreamExtractor {
    private static final Pattern FLASHVARS = Pattern.compile(
            "(?:var\\s+)?flashvars(?:_\\d+)?\\s*=\\s*\\{(.*?)\\};", Pattern.DOTALL);
    private static final Pattern FV_PAIR = Pattern.compile(
            "([A-Za-z0-9_]+)\\s*:\\s*(?:'((?:[^'\\\\]|\\\\.)*)'|\"((?:[^\"\\\\]|\\\\.)*)\"|([^,\\n}]+))");
    private static final Pattern LD_JSON = Pattern.compile(
            "<script[^>]*type=[\"']application/ld\\+json[\"'][^>]*>(.*?)</script>",
            Pattern.DOTALL | Pattern.CASE_INSENSITIVE);
    private static final Pattern CLOCK = Pattern.compile("^\\d+:\\d{2}(?::\\d{2})?$");

    private Document doc;
    private final Map<String, String> fv = new LinkedHashMap<>();
    private JsonObject ld = new JsonObject();

    R34StreamExtractor(final StreamingService service, final LinkHandler handler) {
        super(service, handler);
    }

    /** Parses the single-quoted JavaScript object literal that the player is started with. */
    private static void parseFlashvars(final String body, final Map<String, String> out) {
        final Matcher m = FV_PAIR.matcher(body);
        while (m.find()) {
            final String key = m.group(1);
            String value = m.group(2) != null ? m.group(2)
                    : m.group(3) != null ? m.group(3) : m.group(4);
            if (value == null) {
                value = "";
            }
            value = value.trim().replace("\\'", "'").replace("\\\"", "\"")
                    .replace("\\/", "/").replace("\\\\", "\\");
            out.put(key, value);
        }
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        final String html = R34Utils.get(getUrl());
        doc = R34Utils.parse(html);

        final Matcher fm = FLASHVARS.matcher(html);
        if (fm.find()) {
            parseFlashvars(fm.group(1), fv);
        }

        final Matcher lm = LD_JSON.matcher(html);
        while (lm.find()) {
            try {
                final JsonObject j = JsonParser.object().from(lm.group(1).trim());
                if ("VideoObject".equals(j.getString("@type"))) {
                    ld = j;
                    break;
                }
                final Object graph = j.get("@graph");
                if (graph instanceof JsonArray) {
                    for (final Object o : (JsonArray) graph) {
                        if (o instanceof JsonObject
                                && "VideoObject".equals(((JsonObject) o).getString("@type"))) {
                            ld = (JsonObject) o;
                            break;
                        }
                    }
                }
            } catch (final JsonParserException e) {
                // not the object we look for
            }
        }

        if (fv.isEmpty() && ld.isEmpty() && doc.selectFirst(".vp-desc, .vp-meta") == null) {
            throw new ContentNotAvailableException("Video data not found for " + getId());
        }
    }

    private String fv(final String key) {
        final String v = fv.get(key);
        return v == null ? "" : v.trim();
    }

    private String meta(final String property) {
        final Element e = doc.selectFirst("meta[property=" + property + "], meta[name=" + property + "]");
        return e == null ? "" : e.attr("content").trim();
    }

    @Nonnull
    @Override
    public String getName() {
        final String t = fv("video_title");
        if (!t.isEmpty()) {
            return t;
        }
        final String n = ld.getString("name", "");
        if (!n.isEmpty()) {
            return n;
        }
        final String og = meta("og:title");
        if (!og.isEmpty()) {
            return og;
        }
        final Element h1 = doc.selectFirst("h1.title_video, h1");
        return h1 != null ? h1.text().trim() : "";
    }

    @Override
    public String getThumbnailUrl() {
        final List<Image> list = getThumbnails();
        return list.isEmpty() ? "" : list.get(0).getUrl();
    }

    @Nonnull
    @Override
    public List<Image> getThumbnails() {
        final Set<String> urls = new LinkedHashSet<>();
        final String preview = fv("preview_url");
        if (!preview.isEmpty()) {
            urls.add(preview.startsWith("//") ? "https:" + preview : preview);
        }
        final String ldThumb = ld.getString("thumbnailUrl", "");
        if (!ldThumb.isEmpty()) {
            urls.add(ldThumb);
        }
        final String og = meta("og:image");
        if (!og.isEmpty()) {
            urls.add(og);
        }
        final List<Image> out = new ArrayList<>();
        for (final String u : urls) {
            out.add(new Image(u, Image.HEIGHT_UNKNOWN, Image.WIDTH_UNKNOWN,
                    Image.ResolutionLevel.UNKNOWN));
        }
        return out;
    }

    @Nonnull
    @Override
    public Description getDescription() {
        final Element d = doc.selectFirst("div.vp-desc");
        String text = "";
        if (d != null) {
            String html = d.html();
            html = html.replaceAll("(?i)<br\\s*/?>", "\n")
                    .replaceAll("(?i)</p\\s*>", "\n")
                    .replaceAll("(?i)<[^>]+>", "");
            text = org.jsoup.parser.Parser.unescapeEntities(html, false)
                    .replace("\r\n", "\n").replace('\u00a0', ' ')
                    .replaceAll("[ \\t]+\n", "\n").replaceAll("\n{3,}", "\n\n").trim();
        }
        if (text.isEmpty()) {
            text = ld.getString("description", "").trim();
        }
        return new Description(text, Description.PLAIN_TEXT);
    }

    @Override
    public long getLength() {
        final long iso = R34Utils.parseIsoDuration(ld.getString("duration", ""));
        if (iso >= 0) {
            return iso;
        }
        final String dur = fv("video_duration");
        if (dur.matches("\\d+(\\.\\d+)?")) {
            try {
                return Math.round(Double.parseDouble(dur));
            } catch (final NumberFormatException ignored) {
                // fall through
            }
        }
        for (final Element e : doc.select(".vp-meta .item_info span, .vp-meta .item_info")) {
            final String t = e.text().trim();
            if (CLOCK.matcher(t).matches()) {
                return R34Utils.parseClock(t);
            }
        }
        return -1;
    }

    private static long statCount(final JsonObject ld, final String actionSuffix) {
        final Object o = ld.get("interactionStatistic");
        final List<JsonObject> entries = new ArrayList<>();
        if (o instanceof JsonArray) {
            for (final Object item : (JsonArray) o) {
                if (item instanceof JsonObject) {
                    entries.add((JsonObject) item);
                }
            }
        } else if (o instanceof JsonObject) {
            entries.add((JsonObject) o);
        }
        for (final JsonObject e : entries) {
            final String type = e.getString("interactionType", "");
            if (type.toLowerCase(java.util.Locale.ROOT).endsWith(actionSuffix)) {
                final String raw = String.valueOf(e.get("userInteractionCount"));
                final long n = R34Utils.parseCount(raw);
                if (n >= 0) {
                    return n;
                }
                try {
                    return Long.parseLong(raw.replaceAll("[^0-9]", ""));
                } catch (final NumberFormatException ignored) {
                    // keep looking
                }
            }
        }
        return -1;
    }

    @Override
    public long getViewCount() {
        final long fromLd = statCount(ld, "watchaction");
        if (fromLd >= 0) {
            return fromLd;
        }
        for (final Element e : doc.select(".vp-meta .item_info")) {
            final String t = e.text().trim();
            if (t.contains("(") && t.matches(".*\\d.*")) {
                final long n = R34Utils.parseCount(t);
                if (n >= 0) {
                    return n;
                }
            }
        }
        return -1;
    }

    @Override
    public long getLikeCount() {
        return statCount(ld, "likeaction");
    }

    @Override
    public long getDislikeCount() {
        return -1;
    }

    private String uploadDateRaw() {
        final String d = ld.getString("uploadDate", "");
        return d.isEmpty() ? null : d;
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        return uploadDateRaw();
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() {
        final String d = uploadDateRaw();
        if (d == null) {
            return null;
        }
        try {
            return new DateWrapper(OffsetDateTime.parse(d));
        } catch (final RuntimeException e) {
            return null;
        }
    }

    private Element uploaderAnchor() {
        return doc.selectFirst(".vp-credits a[href*=/members/]");
    }

    @Override
    public String getUploaderUrl() {
        final Element a = uploaderAnchor();
        return a == null ? "" : a.absUrl("href");
    }

    @Override
    public String getUploaderName() {
        final Element a = uploaderAnchor();
        return a == null ? "" : a.text().trim();
    }

    @Override
    public String getUploaderAvatarUrl() {
        final Element img = doc.selectFirst(".vp-credits img");
        final String u = R34Utils.imageUrl(img);
        return u == null ? "" : u;
    }

    @Override
    public boolean isUploaderVerified() {
        return doc.selectFirst(".vp-credits .verified-status, .vp-credits .custom-verified") != null;
    }

    @Override
    public int getAgeLimit() {
        return 18;
    }

    private List<String> groupNames(final String suggestType) {
        final List<String> out = new ArrayList<>();
        final Elements anchors = doc.select(".js-video-suggestion-wrap[data-suggest-type="
                + suggestType + "] a[href]");
        for (final Element a : anchors) {
            final String t = a.text().trim();
            if (!t.isEmpty() && !out.contains(t)) {
                out.add(t);
            }
        }
        return out;
    }

    @Nonnull
    @Override
    public String getCategory() {
        return String.join(", ", groupNames("category"));
    }

    @Nonnull
    @Override
    public List<String> getTags() {
        final List<String> tags = new ArrayList<>(groupNames("tag"));
        if (tags.isEmpty()) {
            final String raw = fv("video_tags");
            if (!raw.isEmpty()) {
                for (final String part : raw.split(",")) {
                    final String t = part.trim();
                    if (!t.isEmpty() && !tags.contains(t)) {
                        tags.add(t);
                    }
                }
            }
        }
        return tags;
    }

    /** Artist/studio names credited on the page; shown in the app as part of nothing else. */
    List<String> getArtists() {
        return groupNames("model");
    }

    @Nonnull
    @Override
    public StreamInfoItemsCollector getRelatedItems() throws ParsingException {
        final StreamInfoItemsCollector c = new StreamInfoItemsCollector(getServiceId());
        final Set<String> seen = new HashSet<>();
        seen.add(getId());
        for (final Element card : R34Utils.relatedCards(doc)) {
            final String id = card.attr("data-video-card-id");
            if (!id.isEmpty() && !seen.add(id)) {
                continue;
            }
            c.commit(new R34StreamInfoItemExtractor(card));
        }
        return c;
    }

    @Nonnull
    @Override
    public List<VideoStream> getVideoStreams() {
        final List<VideoStream> out = new ArrayList<>();
        final Set<String> seenUrls = new HashSet<>();
        final String[][] pairs = {
                {"video_url", "video_url_text"},
                {"video_alt_url", "video_alt_url_text"},
                {"video_alt_url2", "video_alt_url2_text"},
                {"video_alt_url3", "video_alt_url3_text"},
                {"video_alt_url4", "video_alt_url4_text"},
                {"video_alt_url5", "video_alt_url5_text"},
                {"video_alt_url6", "video_alt_url6_text"},
        };
        final Set<String> labels = new HashSet<>();
        for (final String[] pair : pairs) {
            final String url = fv(pair[0]);
            if (url.isEmpty()) {
                continue;
            }
            String label = fv(pair[1]);
            if (label.isEmpty()) {
                final Matcher q = Pattern.compile("_(\\d{3,4})p\\.mp4").matcher(url);
                if (q.find()) {
                    label = q.group(1) + "p";
                }
            }
            if (seenUrls.add(url) && labels.add(label)) {
                out.add(R34Utils.buildVideoStream(url, label, "mp4"));
            }
        }
        if (out.isEmpty()) {
            final String contentUrl = ld.getString("contentUrl", "").trim();
            if (!contentUrl.isEmpty()) {
                out.add(R34Utils.buildVideoStream(contentUrl, "", "mp4"));
            }
        }
        out.sort((a, b) -> Integer.compare(b.getHeight(), a.getHeight()));
        return out;
    }

    @Nonnull
    @Override
    public List<AudioStream> getAudioStreams() {
        return Collections.emptyList();
    }

    @Nonnull
    @Override
    public List<VideoStream> getVideoOnlyStreams() {
        return Collections.emptyList();
    }

    @Override
    public StreamType getStreamType() {
        return StreamType.VIDEO_STREAM;
    }

    @Nonnull
    @Override
    public String getHost() {
        return "rule34video.com";
    }
}
