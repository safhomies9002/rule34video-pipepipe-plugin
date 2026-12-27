package io.github.rule34video;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItemsCollector;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nonnull;

/** Video search results. */
final class R34SearchExtractor extends SearchExtractor {
    private Document first;

    R34SearchExtractor(final Rule34VideoService service, final SearchQueryHandler handler) {
        super(service, handler);
    }

    private String searchUrl(final int page) {
        final String sort = R34SearchQueryHandlerFactory.sortName(getLinkHandler().getSortFilter());
        return R34SearchQueryHandlerFactory.buildUrl(getSearchString(),
                R34SearchQueryHandlerFactory.sortCode(sort), page);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        first = R34Utils.parse(R34Utils.get(searchUrl(1)));
    }

    @Override
    protected InfoItemsPage<InfoItem> getInitialPageInternal() throws ExtractionException {
        return toPage(first, 1);
    }

    @Override
    protected InfoItemsPage<InfoItem> getPageInternal(final Page page)
            throws IOException, ExtractionException {
        final Document doc = R34Utils.parse(R34Utils.get(page.getUrl()));
        return toPage(doc, Integer.parseInt(page.getId()));
    }

    private InfoItemsPage<InfoItem> toPage(final Document doc, final int n)
            throws ExtractionException {
        final List<InfoItem> items = new ArrayList<>();
        final StreamInfoItemsCollector c = new StreamInfoItemsCollector(getServiceId());
        for (final Element card : R34Utils.listCards(doc)) {
            c.commit(new R34StreamInfoItemExtractor(card));
        }
        items.addAll(c.getItems());
        final Page next = R34Utils.hasNext(doc)
                ? new Page(searchUrl(n + 1), String.valueOf(n + 1)) : null;
        return new InfoItemsPage<>(items, next, c.getErrors());
    }
}
