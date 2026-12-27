package io.github.rule34video;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.stream.DeliveryMethod;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.io.IOException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** Page fetching and parsing helpers for rule34video.com. */
final class R34Utils {
    static final String BASE = "https://rule34video.com";
    static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) "
            + "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";

    private static final Pattern COUNT = Pattern.compile("^([0-9][0-9.,]*)\\s*([KkMmBb]?)$");
    private static final Pattern CLOCK = Pattern.compile("^(?:(\\d+):)?(\\d+):(\\d{2})$");
    private static final Pattern PARENS = Pattern.compile("\\(([0-9][0-9.,]*)\\)");
    private static final Pattern VIDEO_PATH = Pattern.compile("/(?:video|embed|videos)/(\\d+)");
    private static final Pattern RELATIVE = Pattern.compile(
            "^\\s*(\\d+)\\s+(second|minute|hour|day|week|month|year)s?\\s+ago\\s*$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TODAY = Pattern.compile("^\\s*(just now|today|yesterday)\\s*$",
            Pattern.CASE_INSENSITIVE);

    private R34Utils() {
    }

    static String urlEncode(final String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }

    private static Map<String, List<String>> headers(final String referer) {
        final Map<String, List<String>> h = new LinkedHashMap<>();
        final List<String> ua = new ArrayList<>();
        ua.add(UA);
        h.put("User-Agent", ua);
        final List<String> lang = new ArrayList<>();
        lang.add("en-US,en;q=0.9");
        h.put("Accept-Language", lang);
        if (referer != null) {
            final List<String> ref = new ArrayList<>();
            ref.add(referer);
            h.put("Referer", ref);
        }
        return h;
    }

    /** Fetches a page of the site. An answer that is not a normal page is reported, never worked around. */
    static String get(final String url) throws IOException, ExtractionException {
        final Response r = NewPipe.getDownloader().get(url, headers(BASE + "/"));
        final int code = r.responseCode();
        if (code == 404) {
            throw new ContentNotAvailableException("Not found: " + url);
        }
        if (code == 410 || code == 451) {
            throw new ContentNotAvailableException("The site answered " + code + " for " + url);
        }
        if (code != 200) {
            throw new ContentNotAvailableException("The site answered " + code
                    + " for " + url + ". It may be blocking this network or asking for a login.");
        }
        final String body = r.responseBody();
        if (body == null || body.isEmpty()) {
            throw new ParsingException("Empty response from " + url);
        }
        return body;
    }

    static Document parse(final String html) {
        return Jsoup.parse(html, BASE);
    }

    static String param(final String url, final String key) {
        final Matcher m = Pattern.compile("[?&]" + Pattern.quote(key) + "=([^&#]*)")
                .matcher(url);
        return m.find() ? URLDecoder.decode(m.group(1), StandardCharsets.UTF_8) : "";
    }

    /** The numeric video id of a /video/&lt;id&gt;/ or /embed/&lt;id&gt; link, or an empty string. */
    @Nonnull
    static String videoId(final String url) {
        final Matcher m = VIDEO_PATH.matcher(url);
        if (m.find()) {
            return m.group(1);
        }
        final String v = param(url, "video_id");
        return v.matches("\\d+") ? v : "";
    }

    /**
     * The main video cards of a list page (category, model, tag, member, latest, top or search).
     * Member pages use a different card layout, which the item extractor also understands.
     */
    @Nonnull
    static List<Element> listCards(final Document doc) {
        Elements found = doc.select(
                "#custom_list_videos_common_videos_items .item[data-video-card-id], "
                + "#custom_list_videos_latest_videos_list_items .item[data-video-card-id], "
                + "#custom_list_videos_most_recent_videos_items .item[data-video-card-id], "
                + "#custom_list_videos_videos_list_search_items .item[data-video-card-id], "
                + "#list_videos_uploaded_videos_items .item[data-video-card-id]");
        if (found.isEmpty()) {
            found = doc.select(".thumbs > .item[data-video-card-id], .ma-grid > .item[data-video-card-id]");
        }
        return new ArrayList<>(found);
    }

    /** The related videos of a video page. */
    @Nonnull
    static List<Element> relatedCards(final Document doc) {
        Elements found = doc.select("#custom_list_videos_related_videos_items .item[data-video-card-id]");
        if (found.isEmpty()) {
            found = doc.select(".item.thumb[data-video-card-id]");
        }
        return new ArrayList<>(found);
    }

    /** Whether the list page has a following page (the site marks it with a "next" pager link). */
    static boolean hasNext(final Document doc) {
        if (doc.selectFirst("a[rel~=next][href]") != null) {
            return true;
        }
        final Element lister = doc.selectFirst(".fs-list[data-page][data-pages]");
        if (lister != null) {
            try {
                return Integer.parseInt(lister.attr("data-page"))
                        < Integer.parseInt(lister.attr("data-pages"));
            } catch (final NumberFormatException ignored) {
                // fall through
            }
        }
        return doc.selectFirst(".pagination .pager.next a") != null;
    }

    /**
     * "256K" gives 256000, "1.2M" gives 1200000, "1,234" gives 1234, "5.5K (5,476)" gives 5476;
     * -1 when unknown.
     */
    static long parseCount(final String raw) {
        if (raw == null) {
            return -1;
        }
        final String text = raw.trim().replaceFirst("^(?i)(views?|comments?)\\s*:?\\s*", "");
        final Matcher p = PARENS.matcher(text);
        if (p.find()) {
            final String inner = p.group(1).replace(",", "").replace(".", "");
            try {
                return Long.parseLong(inner);
            } catch (final NumberFormatException ignored) {
                // try the plain number below
            }
        }
        final Matcher m = COUNT.matcher(text);
        if (!m.matches()) {
            return -1;
        }
        try {
            final double n = Double.parseDouble(m.group(1).replace(",", ""));
            final String unit = m.group(2).toLowerCase(Locale.ROOT);
            final double mult = unit.equals("k") ? 1e3 : unit.equals("m") ? 1e6
                    : unit.equals("b") ? 1e9 : 1;
            return Math.round(n * mult);
        } catch (final NumberFormatException e) {
            return -1;
        }
    }

    /** "10:05" or "1:02:03" in seconds; -1 when unknown. */
    static long parseClock(final String text) {
        if (text == null) {
            return -1;
        }
        final Matcher m = CLOCK.matcher(text.trim());
        if (!m.matches()) {
            return -1;
        }
        final long h = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
        return h * 3600 + Long.parseLong(m.group(2)) * 60 + Long.parseLong(m.group(3));
    }

    /** Parses an ISO-8601 duration such as "PT0H1M42S" into seconds; -1 when unknown. */
    static long parseIsoDuration(final String text) {
        if (text == null || text.isEmpty()) {
            return -1;
        }
        final Matcher m = Pattern.compile(
                "P(?:(\\d+)D)?(?:T(?:(\\d+)H)?(?:(\\d+)M)?(?:(\\d+(?:\\.\\d+)?)S)?)?")
                .matcher(text.trim());
        if (!m.matches()) {
            return -1;
        }
        long s = 0;
        if (m.group(1) != null) {
            s += Long.parseLong(m.group(1)) * 86400;
        }
        if (m.group(2) != null) {
            s += Long.parseLong(m.group(2)) * 3600;
        }
        if (m.group(3) != null) {
            s += Long.parseLong(m.group(3)) * 60;
        }
        if (m.group(4) != null) {
            s += Math.round(Double.parseDouble(m.group(4)));
        }
        return s;
    }

    /**
     * The site mostly shows words such as "3 hours ago" on cards. This gives an approximate
     * timestamp so that the app can sort and show the item; null when it cannot be understood.
     */
    @Nullable
    static OffsetDateTime parseRelativeDate(@Nullable final String raw) {
        if (raw == null) {
            return null;
        }
        final String text = raw.replaceFirst("(?i)^Submitted\\s*:\\s*", "").trim();
        final OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        final Matcher today = TODAY.matcher(text);
        if (today.matches()) {
            final String w = today.group(1).toLowerCase(Locale.ROOT);
            if (w.equals("yesterday")) {
                return now.minusDays(1);
            }
            return now;
        }
        final Matcher m = RELATIVE.matcher(text);
        if (!m.matches()) {
            return null;
        }
        final long n = Long.parseLong(m.group(1));
        switch (m.group(2).toLowerCase(Locale.ROOT)) {
            case "second": return now.minusSeconds(n);
            case "minute": return now.minusMinutes(n);
            case "hour": return now.minusHours(n);
            case "day": return now.minusDays(n);
            case "week": return now.minusWeeks(n);
            case "month": return now.minusMonths(n);
            case "year": return now.minusYears(n);
            default: return null;
        }
    }

    private static final Pattern THUMB_DATE = Pattern.compile("/videos_screenshots/(\\d{4})(\\d{2})/");

    /** Some thumbnails carry the upload month in their path; not used as an exact date. */
    @Nullable
    static OffsetDateTime dateFromThumb(@Nullable final String url) {
        if (url == null) {
            return null;
        }
        final Matcher m = THUMB_DATE.matcher(url);
        if (!m.find()) {
            return null;
        }
        try {
            return LocalDate.of(Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), 1)
                    .atStartOfDay().atOffset(ZoneOffset.UTC);
        } catch (final RuntimeException e) {
            return null;
        }
    }

    /** The best image URL of a card or tile, skipping lazy-load placeholders. */
    @Nullable
    static String imageUrl(@Nullable final Element img) {
        if (img == null) {
            return null;
        }
        for (final String attr : new String[] {"data-rd-src", "data-rd-jpg", "data-src", "src"}) {
            final String v = img.absUrl(attr);
            if (!v.isEmpty() && !v.startsWith("data:")) {
                return v;
            }
        }
        return null;
    }

    /** Creates a progressive or HLS video stream from a URL and a quality label such as "720p". */
    @Nonnull
    static VideoStream buildVideoStream(final String rawUrl, final String label,
                                        final String idPrefix) {
        String url = rawUrl.trim();
        if (url.startsWith("//")) {
            url = "https:" + url;
        } else if (url.startsWith("/")) {
            url = BASE + url;
        }
        final boolean hls = url.contains(".m3u8");
        int height = 0;
        final Matcher m = Pattern.compile("(\\d{3,4})[pP]?").matcher(label == null ? "" : label);
        if (m.find()) {
            try {
                height = Integer.parseInt(m.group(1));
            } catch (final NumberFormatException ignored) {
                height = 0;
            }
        }
        final int width = height > 0 ? Math.round(height * 16f / 9f) : 0;
        final String resolution = (label == null || label.trim().isEmpty())
                ? (height > 0 ? height + "p" : "MP4") : label.trim();
        final Map<String, String> headers = new LinkedHashMap<>();
        headers.put("Referer", BASE + "/");
        return new VideoStream.Builder()
                .setId(idPrefix + "-" + (height > 0 ? height : resolution))
                .setContent(url, true)
                .setMediaFormat(org.schabi.newpipe.extractor.MediaFormat.MPEG_4)
                .setDeliveryMethod(hls ? DeliveryMethod.HLS : DeliveryMethod.PROGRESSIVE_HTTP)
                .setIsVideoOnly(false)
                .setResolution(resolution)
                .setHeight(height)
                .setWidth(width)
                .setRequestHeaders(headers)
                .build();
    }
}
