package io.github.rule34video;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ChannelTabs;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.search.filter.Filter;
import org.schabi.newpipe.extractor.search.filter.FilterItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * An artist page (/models/&lt;slug&gt;/), an uploader page (/members/&lt;id&gt;/videos/),
 * a category page (/categories/&lt;slug&gt;/) or a tag page (/tags/&lt;slug&gt;/), with its videos.
 */
final class R34ChannelExtractor extends ChannelExtractor {
    private Document doc;

    R34ChannelExtractor(final StreamingService service, final ListLinkHandler handler) {
        super(service, handler);
    }

    private String kind() throws ParsingException {
        final String id = getId();
        final int slash = id.indexOf('/');
        return slash < 0 ? "" : id.substring(0, slash);
    }

    private String slug() throws ParsingException {
        final String id = getId();
        final int slash = id.indexOf('/');
        return slash < 0 ? id : id.substring(slash + 1);
    }

    /** The site's sort code of the chosen sort; the newest videos come first by default. */
    private String sortCode() throws ParsingException {
        final List<FilterItem> chosen = getLinkHandler().getSortFilter();
        final String name = chosen == null || chosen.isEmpty() ? "" : chosen.get(0).getName();
        if (R34ChannelLinkHandlerFactory.SORT_VIEWED.equals(name)) {
            return "video_viewed";
        }
        if (R34ChannelLinkHandlerFactory.SORT_TOP_RATED.equals(name)) {
            return "rating";
        }
        if (R34ChannelLinkHandlerFactory.SORT_LONGEST.equals(name)) {
            return "duration";
        }
        // Member pages treat an empty sort as newest; the other lists name it post_date.
        return "member".equals(kind()) ? "" : "post_date";
    }

    private String videosUrl(final int page) throws ParsingException {
        final String code = sortCode();
        final String listParam = "member".equals(kind()) ? "from_videos=" + page : "from=" + page;
        final StringBuilder query = new StringBuilder();
        if (!code.isEmpty()) {
            query.append("sort_by=").append(code);
        }
        if (page > 1) {
            if (query.length() > 0) {
                query.append('&');
            }
            query.append(listParam);
        }
        final String suffix = query.length() > 0 ? "?" + query : "";
        switch (kind()) {
            case "model":
                return R34Utils.BASE + "/models/" + slug() + "/" + suffix;
            case "member":
                return R34Utils.BASE + "/members/" + slug() + "/videos/" + suffix;
            case "category":
                return R34Utils.BASE + "/categories/" + slug() + "/" + suffix;
            case "tag":
                return R34Utils.BASE + "/tags/" + slug() + "/" + suffix;
            default:
                throw new ParsingException("Unsupported channel id: " + getId());
        }
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        doc = R34Utils.parse(R34Utils.get(videosUrl(1)));
    }

    private String meta(final String property) {
        final Element e = doc.selectFirst("meta[property=" + property + "], meta[name=" + property + "]");
        return e == null ? "" : e.attr("content").trim();
    }

    @Nonnull
    @Override
    public String getName() throws ParsingException {
        if ("member".equals(kind())) {
            final Element h1 = doc.selectFirst("h1#rdp-name");
            if (h1 != null && !h1.text().trim().isEmpty()) {
                return h1.text().trim();
            }
        }
        if ("tag".equals(kind())) {
            final Element h1 = doc.selectFirst("h1.title");
            if (h1 != null) {
                final String t = h1.text().replaceAll("\\s*\\([\\d.,]+\\)\\s*$", "").trim();
                final String[] parts = t.split("(?i)tagged with\\s*");
                if (parts.length > 1 && !parts[1].trim().isEmpty()) {
                    return parts[1].trim();
                }
            }
        } else {
            final Element span = doc.selectFirst("h1.title > span:not(.total_results)");
            if (span != null && !span.text().trim().isEmpty()) {
                return span.text().trim();
            }
            final Element brand = doc.selectFirst(".brand_inform .title");
            if (brand != null && !brand.text().trim().isEmpty()) {
                return brand.ownText().trim().isEmpty() ? brand.text().trim() : brand.ownText().trim();
            }
        }
        final String og = meta("og:title");
        return og.isEmpty() ? slug() : og;
    }

    @Nullable
    @Override
    public String getAvatarUrl() throws ParsingException {
        if ("member".equals(kind())) {
            final Element img = doc.selectFirst(".ma-av img");
            final String u = R34Utils.imageUrl(img);
            if (u != null) {
                return u;
            }
        }
        return "";
    }

    @Nullable
    @Override
    public String getBannerUrl() throws ParsingException {
        if ("member".equals(kind())) {
            final Element img = doc.selectFirst(".ma-hero__cover");
            final String u = R34Utils.imageUrl(img);
            if (u != null) {
                return u;
            }
        }
        return "";
    }

    @Override
    public long getSubscriberCount() {
        return UNKNOWN_SUBSCRIBER_COUNT;
    }

    @Override
    public String getDescription() throws ParsingException {
        if ("member".equals(kind())) {
            final Element p = doc.selectFirst(".ma-hero__id p");
            if (p != null && !p.text().trim().isEmpty()) {
                return p.text().trim();
            }
        }
        final String og = meta("og:description");
        if (!og.isEmpty()) {
            return og;
        }
        final String d = meta("description");
        return d;
    }

    @Override
    public boolean isVerified() throws ParsingException {
        return "member".equals(kind())
                && doc.selectFirst(".ma-verified, .ma-hero__id .custom-verified") != null;
    }

    @Nonnull
    @Override
    public List<ListLinkHandler> getTabs() throws ParsingException {
        final List<FilterItem> content = Collections.singletonList(
                new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, ChannelTabs.VIDEOS));
        return Collections.singletonList(getService().getChannelTabLHFactory()
                .fromQuery(getId(), content, null));
    }

    @Nonnull
    @Override
    public InfoItemsPage<StreamInfoItem> getInitialPage() throws ParsingException {
        return toPage(doc, 1);
    }

    @Override
    public InfoItemsPage<StreamInfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        final int n = Integer.parseInt(page.getId());
        return toPage(R34Utils.parse(R34Utils.get(videosUrl(n))), n);
    }

    private InfoItemsPage<StreamInfoItem> toPage(final Document d, final int n)
            throws ParsingException {
        final StreamInfoItemsCollector c = new StreamInfoItemsCollector(getServiceId());
        for (final Element card : R34Utils.listCards(d)) {
            c.commit(new R34StreamInfoItemExtractor(card));
        }
        final Page next = R34Utils.hasNext(d)
                ? new Page(videosUrl(n + 1), String.valueOf(n + 1)) : null;
        return new InfoItemsPage<>(c, next);
    }
}
