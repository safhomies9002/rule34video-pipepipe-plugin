package io.github.rule34video;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.stream.StreamInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.StreamType;

import java.time.OffsetDateTime;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * One video card of a list page. Handles both the standard card used on category, artist, tag,
 * search and latest pages and the compact card used on member (uploader) pages.
 */
final class R34StreamInfoItemExtractor implements StreamInfoItemExtractor {
    private final Element card;
    private final boolean memberCard;

    R34StreamInfoItemExtractor(final Element card) {
        this.card = card;
        this.memberCard = card.hasClass("ma-v");
    }

    @Override
    public StreamType getStreamType() {
        return StreamType.VIDEO_STREAM;
    }

    private static String nonEmpty(final String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    public String getName() throws ParsingException {
        String title = "";
        if (memberCard) {
            title = nonEmpty(card.attr("data-title"));
        }
        if (title.isEmpty()) {
            final Element a = card.selectFirst("a.th, a.ma-thumb, a.ma-v__t");
            if (a != null) {
                title = nonEmpty(a.attr("title"));
            }
        }
        if (title.isEmpty()) {
            final Element t = card.selectFirst(".thumb_title, .ma-v__t");
            if (t != null) {
                title = nonEmpty(t.text());
            }
        }
        if (title.isEmpty()) {
            final Element img = card.selectFirst("img");
            if (img != null) {
                title = nonEmpty(img.attr("alt"));
            }
        }
        if (title.isEmpty()) {
            throw new ParsingException("No title on video card");
        }
        return title;
    }

    @Override
    public String getUrl() throws ParsingException {
        if (memberCard) {
            String u = nonEmpty(card.attr("data-url"));
            if (!u.isEmpty()) {
                return u;
            }
            final Element a = card.selectFirst("a.ma-thumb[href], a.ma-v__t[href]");
            if (a != null) {
                return a.absUrl("href");
            }
        }
        final Element a = card.selectFirst("a.th[href], a.ma-thumb[href], a[href*=/video/]");
        if (a == null) {
            throw new ParsingException("No video link on card");
        }
        return a.absUrl("href");
    }

    @Override
    public String getThumbnailUrl() {
        return R34Utils.imageUrl(card.selectFirst("img.thumb, img"));
    }

    @Override
    public long getDuration() {
        if (memberCard) {
            final String dur = card.attr("data-dur").trim();
            if (dur.matches("\\d+")) {
                try {
                    return Long.parseLong(dur);
                } catch (final NumberFormatException ignored) {
                    // fall through
                }
            }
            final Element d = card.selectFirst(".ma-dur");
            if (d != null) {
                final long secs = R34Utils.parseClock(d.text());
                if (secs >= 0) {
                    return secs;
                }
            }
        }
        final Element d = card.selectFirst(".time");
        return d == null ? -1 : R34Utils.parseClock(d.text());
    }

    @Override
    public long getViewCount() {
        if (memberCard) {
            final String v = card.attr("data-views").trim();
            if (v.matches("\\d+")) {
                try {
                    return Long.parseLong(v);
                } catch (final NumberFormatException ignored) {
                    // fall through
                }
            }
            for (final Element span : card.select(".ma-v__m span")) {
                if (span.text().toLowerCase(java.util.Locale.ROOT).contains("view")) {
                    return R34Utils.parseCount(span.text());
                }
            }
            return -1;
        }
        final Element v = card.selectFirst(".video-views-count");
        if (v == null) {
            return -1;
        }
        final String title = v.attr("title").trim();
        return R34Utils.parseCount(title.isEmpty() ? v.text() : title);
    }

    @Nonnull
    @Override
    public String getUploaderName() {
        return "";
    }

    @Override
    public String getUploaderUrl() {
        return "";
    }

    private String relativeDate() {
        if (memberCard) {
            for (final Element span : card.select(".ma-v__m span")) {
                final String t = span.text().trim();
                if (t.toLowerCase(java.util.Locale.ROOT).matches(".*(ago|just now|today|yesterday).*")) {
                    return t;
                }
            }
            return "";
        }
        final Element added = card.selectFirst(".added");
        if (added == null) {
            return "";
        }
        return added.text().replaceFirst("(?i)^Submitted\\s*:\\s*", "").trim();
    }

    @Nullable
    @Override
    public String getTextualUploadDate() {
        final String d = relativeDate();
        return d.isEmpty() ? null : d;
    }

    @Nullable
    @Override
    public DateWrapper getUploadDate() {
        final OffsetDateTime d = R34Utils.parseRelativeDate(relativeDate());
        return d == null ? null : new DateWrapper(d, true);
    }
}
