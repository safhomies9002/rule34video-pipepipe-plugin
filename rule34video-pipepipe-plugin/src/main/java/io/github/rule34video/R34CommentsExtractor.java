package io.github.rule34video;

import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.comments.CommentsInfoItem;
import org.schabi.newpipe.extractor.comments.CommentsInfoItemsCollector;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;

import java.io.IOException;

import javax.annotation.Nonnull;

/**
 * The comments that the video page renders into its comment tab. The site loads further pages
 * only for signed-in sessions, so what is public is returned as a single page.
 */
final class R34CommentsExtractor extends CommentsExtractor {
    private Document doc;

    R34CommentsExtractor(final Rule34VideoService service, final ListLinkHandler handler) {
        super(service, handler);
    }

    @Override
    public void onFetchPage(@Nonnull final Downloader downloader)
            throws IOException, ExtractionException {
        doc = R34Utils.parse(R34Utils.get(getUrl()));
    }

    @Nonnull
    @Override
    public InfoItemsPage<CommentsInfoItem> getInitialPage() throws ParsingException {
        return toPage(doc);
    }

    @Override
    public InfoItemsPage<CommentsInfoItem> getPage(final Page page) {
        return new InfoItemsPage<>(new CommentsInfoItemsCollector(getServiceId()), null);
    }

    private InfoItemsPage<CommentsInfoItem> toPage(final Document d) throws ParsingException {
        final CommentsInfoItemsCollector c = new CommentsInfoItemsCollector(getServiceId());
        Elements blocks = d.select("#video_comments_video_comments_items .item[data-comment-id]");
        if (blocks.isEmpty()) {
            blocks = d.select(".item[data-comment-id]");
        }
        for (final Element block : blocks) {
            c.commit(new R34CommentExtractor(block, getUrl()));
        }
        return new InfoItemsPage<>(c, null);
    }
}
