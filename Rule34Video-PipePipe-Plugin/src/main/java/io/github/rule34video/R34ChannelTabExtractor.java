package io.github.rule34video;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.channel.ChannelTabExtractor;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

import javax.annotation.Nonnull;

/** The videos of an artist, uploader, category or tag in the order chosen with the sort button. */
final class R34ChannelTabExtractor extends ChannelTabExtractor {
    private final R34ChannelExtractor inner;

    R34ChannelTabExtractor(final Rule34VideoService service, final ListLinkHandler handler)
            throws ExtractionException {
        super(service, handler);
        inner = new R34ChannelExtractor(service, service.getChannelLHFactory().fromQuery(
                handler.getId(), Collections.emptyList(), handler.getSortFilter()));
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        inner.fetchPage();
    }

    @Nonnull
    @Override
    public InfoItemsPage<InfoItem> getInitialPage() throws IOException, ExtractionException {
        final InfoItemsPage<? extends InfoItem> p = inner.getInitialPage();
        return new InfoItemsPage<>(new ArrayList<InfoItem>(p.getItems()), p.getNextPage(),
                p.getErrors());
    }

    @Override
    public InfoItemsPage<InfoItem> getPage(final Page page)
            throws IOException, ExtractionException {
        final InfoItemsPage<? extends InfoItem> p = inner.getPage(page);
        return new InfoItemsPage<>(new ArrayList<InfoItem>(p.getItems()), p.getNextPage(),
                p.getErrors());
    }
}
