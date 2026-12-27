package io.github.rule34video;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelInfoItemsCollector;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

/** Newest, Most viewed, Top rated lists and the Categories and Artists directories. */
final class R34KioskExtractor extends KioskExtractor<InfoItem> {
    private Document first;

    R34KioskExtractor(final StreamingService service, final ListLinkHandler handler,
                      final String kioskId) {
        super(service, handler, kioskId);
    }

    @Nonnull
    @Override
    public String getName() {
        return getId();
    }

    private String url(final int page) {
        final String base = R34Utils.BASE;
        String path;
        switch (getId()) {
            case R34KioskLinkHandlerFactory.MOST_VIEWED:
                path = "/most-popular/";
                break;
            case R34KioskLinkHandlerFactory.TOP_RATED:
                path = "/top-rated/";
                break;
            case R34KioskLinkHandlerFactory.CATEGORIES:
                path = "/categories/";
                break;
            case R34KioskLinkHandlerFactory.ARTISTS:
                path = "/models/";
                break;
            default:
                path = "/latest-updates/";
                break;
        }
        return base + path + (page > 1 ? "?from=" + page : "");
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        first = R34Utils.parse(R34Utils.get(url(1)));
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() throws IOException, ExtractionException {
        return toPage(first, 1);
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        final int n = Integer.parseInt(page.getId());
        return toPage(R34Utils.parse(R34Utils.get(url(n))), n);
    }

    private InfoItemsPage<InfoItem> toPage(final Document doc, final int n)
            throws ExtractionException {
        final List<InfoItem> items = new ArrayList<>();
        List<Throwable> errors;
        if (R34KioskLinkHandlerFactory.CATEGORIES.equals(getId())) {
            final ChannelInfoItemsCollector c = new ChannelInfoItemsCollector(getServiceId());
            for (final Element tile : doc.select("#list_categories_categories_list_items > .item")) {
                final R34ChannelInfoItemExtractor x = R34ChannelInfoItemExtractor.categoryTile(tile);
                if (x != null) {
                    c.commit(x);
                }
            }
            items.addAll(c.getItems());
            errors = c.getErrors();
        } else if (R34KioskLinkHandlerFactory.ARTISTS.equals(getId())) {
            final ChannelInfoItemsCollector c = new ChannelInfoItemsCollector(getServiceId());
            for (final Element tile : doc.select("#list_models_models_list_items > .item")) {
                final R34ChannelInfoItemExtractor x = R34ChannelInfoItemExtractor.modelTile(tile);
                if (x != null) {
                    c.commit(x);
                }
            }
            items.addAll(c.getItems());
            errors = c.getErrors();
        } else {
            final StreamInfoItemsCollector c = new StreamInfoItemsCollector(getServiceId());
            for (final Element card : R34Utils.listCards(doc)) {
                c.commit(new R34StreamInfoItemExtractor(card));
            }
            items.addAll(c.getItems());
            errors = c.getErrors();
        }
        final Page next = R34Utils.hasNext(doc)
                ? new Page(url(n + 1), String.valueOf(n + 1)) : null;
        return new InfoItemsPage<>(items, next, errors);
    }
}
