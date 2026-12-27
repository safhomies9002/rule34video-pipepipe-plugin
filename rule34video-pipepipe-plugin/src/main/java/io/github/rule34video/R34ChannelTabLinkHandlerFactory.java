package io.github.rule34video;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ChannelTabs;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.search.filter.Filter;
import org.schabi.newpipe.extractor.search.filter.FilterItem;

import java.util.Collections;
import java.util.List;

/**
 * The "Videos" tab of an artist/uploader/category/tag page. The app shows its sort button only
 * when the service has a tab handler with sort options, so the channel handler's sort options
 * are offered here too.
 */
final class R34ChannelTabLinkHandlerFactory extends ListLinkHandlerFactory {
    private final R34ChannelLinkHandlerFactory channels;

    R34ChannelTabLinkHandlerFactory(final R34ChannelLinkHandlerFactory channels) {
        this.channels = channels;
    }

    @Override
    public String getUrl(final String id, final List<FilterItem> contentFilter,
                         final List<FilterItem> sortFilter) throws ParsingException {
        // Only the videos tab exists. Searching inside a channel is not supported.
        if (contentFilter != null && !contentFilter.isEmpty()
                && !ChannelTabs.VIDEOS.equals(contentFilter.get(0).getName())) {
            throw new ParsingException("Tab not supported: " + contentFilter.get(0).getName());
        }
        return channels.getUrl(id, Collections.emptyList(), null);
    }

    @Override
    public String getId(final String url) throws ParsingException {
        return channels.getId(url);
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        return false;
    }

    @Override
    public Filter getAvailableSortFilter() {
        return channels.getAvailableSortFilter();
    }
}
