package io.github.rule34video;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemExtractor;
import org.schabi.newpipe.extractor.exceptions.ParsingException;

import javax.annotation.Nullable;

/** An artist or category tile of the site's directory pages; its page lists videos. */
final class R34ChannelInfoItemExtractor implements ChannelInfoItemExtractor {
    private final String name;
    private final String url;
    @Nullable
    private final String thumbnail;
    private final long videoCount;

    private R34ChannelInfoItemExtractor(final String name, final String url,
                                        @Nullable final String thumbnail, final long videoCount) {
        this.name = name;
        this.url = url;
        this.thumbnail = thumbnail;
        this.videoCount = videoCount;
    }

    /** A tile of the artists directory: {@code <div class="item"><a class="wrap_item" href=...>}. */
    @Nullable
    static R34ChannelInfoItemExtractor modelTile(final Element tile) {
        final Element a = tile.selectFirst("a.wrap_item[href], a[href*=/models/]");
        if (a == null) {
            return null;
        }
        final Element img = tile.selectFirst("img");
        String name = img == null ? "" : img.attr("alt").trim();
        if (name.isEmpty()) {
            final Element n = tile.selectFirst(".name");
            if (n != null) {
                name = n.ownText().trim();
                if (name.isEmpty()) {
                    name = n.text().trim();
                }
            }
        }
        if (name.isEmpty()) {
            return null;
        }
        return new R34ChannelInfoItemExtractor(name, a.absUrl("href"), R34Utils.imageUrl(img), -1);
    }

    /** A tile of the categories directory: {@code <div class="thumb item"><a class="th" href=...>}. */
    @Nullable
    static R34ChannelInfoItemExtractor categoryTile(final Element tile) {
        final Element a = tile.selectFirst("a.th[href], a[href*=/categories/]");
        if (a == null) {
            return null;
        }
        final Element t = tile.selectFirst(".thumb_title");
        String name = t == null ? "" : t.text().trim();
        if (name.isEmpty()) {
            final Element img = tile.selectFirst("img");
            name = img == null ? "" : img.attr("alt").trim();
        }
        if (name.isEmpty()) {
            return null;
        }
        return new R34ChannelInfoItemExtractor(name, a.absUrl("href"),
                R34Utils.imageUrl(tile.selectFirst("img")), -1);
    }

    @Override
    public String getName() throws ParsingException {
        return name;
    }

    @Override
    public String getUrl() throws ParsingException {
        return url;
    }

    @Nullable
    @Override
    public String getThumbnailUrl() {
        return thumbnail == null || thumbnail.isEmpty() ? null : thumbnail;
    }

    @Override
    public String getDescription() {
        return "";
    }

    @Override
    public long getSubscriberCount() {
        return -1;
    }

    @Override
    public long getStreamCount() {
        return videoCount;
    }

    @Override
    public boolean isVerified() {
        return false;
    }
}
