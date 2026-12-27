package io.github.rule34video;

import static java.util.Collections.singletonList;
import static org.schabi.newpipe.extractor.StreamingService.ServiceInfo.MediaCapability.VIDEO;

import org.schabi.newpipe.extractor.StreamingService;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.ChannelTabExtractor;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.exceptions.ExtractionException;
import org.schabi.newpipe.extractor.kiosk.KioskList;
import org.schabi.newpipe.extractor.linkhandler.LinkHandler;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.playlist.PlaylistExtractor;
import org.schabi.newpipe.extractor.plugin.PluginPreferences;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.subscription.SubscriptionExtractor;
import org.schabi.newpipe.extractor.suggestion.SuggestionExtractor;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Collections;
import java.util.Map;

/** rule34video.com: kiosks, search, uploader/artist/category/tag pages, related videos and playback. */
public class Rule34VideoService extends StreamingService {
    private final LinkHandlerFactory streamLHFactory = new R34StreamLinkHandlerFactory();
    private final ListLinkHandlerFactory kioskLHFactory = new R34KioskLinkHandlerFactory();
    private final R34ChannelLinkHandlerFactory channelLHFactory = new R34ChannelLinkHandlerFactory();
    private final ListLinkHandlerFactory commentsLHFactory = new R34CommentsLinkHandlerFactory();
    private final ListLinkHandlerFactory channelTabLHFactory =
            new R34ChannelTabLinkHandlerFactory(channelLHFactory);
    private final SearchQueryHandlerFactory searchQHFactory = new R34SearchQueryHandlerFactory();

    public Rule34VideoService(final int id, final PluginPreferences preferences) {
        super(id, "Rule34Video", singletonList(VIDEO));
    }

    /** The site's image servers may refuse requests without a Referer from the site. */
    @Override
    public Map<String, String> getImageRequestHeaders(final String imageUrl) {
        try {
            final String host = new URI(imageUrl).getHost();
            if (host != null && (host.equals("rule34video.com") || host.endsWith(".rule34video.com")
                    || host.equals("r34video.com") || host.endsWith(".r34video.com"))) {
                return Collections.singletonMap("Referer", R34Utils.BASE + "/");
            }
        } catch (final URISyntaxException e) {
            // not a url we know
        }
        return null;
    }

    @Override
    public String getBaseUrl() {
        return R34Utils.BASE;
    }

    @Override
    public LinkHandlerFactory getStreamLHFactory() {
        return streamLHFactory;
    }

    @Override
    public R34ChannelLinkHandlerFactory getChannelLHFactory() {
        return channelLHFactory;
    }

    @Override
    public ListLinkHandlerFactory getChannelTabLHFactory() {
        return channelTabLHFactory;
    }

    @Override
    public ListLinkHandlerFactory getPlaylistLHFactory() {
        return null;
    }

    @Override
    public SearchQueryHandlerFactory getSearchQHFactory() {
        return searchQHFactory;
    }

    @Override
    public ListLinkHandlerFactory getCommentsLHFactory() {
        return commentsLHFactory;
    }

    @Override
    public SearchExtractor getSearchExtractor(final SearchQueryHandler queryHandler) {
        return new R34SearchExtractor(this, queryHandler);
    }

    @Override
    public SuggestionExtractor getSuggestionExtractor() {
        // The site's autocomplete endpoint answers only signed-in sessions; search still works.
        return null;
    }

    @Override
    public SubscriptionExtractor getSubscriptionExtractor() {
        return null;
    }

    @Override
    public KioskList getKioskList() throws ExtractionException {
        final KioskList list = new KioskList(this);
        try {
            for (final String id : R34KioskLinkHandlerFactory.KIOSKS) {
                list.addKioskEntry((service, url, kioskId) -> new R34KioskExtractor(
                        service, kioskLHFactory.fromUrl(url), kioskId), kioskLHFactory, id);
            }
            list.setDefaultKiosk(R34KioskLinkHandlerFactory.NEWEST);
        } catch (final Exception e) {
            throw new ExtractionException(e);
        }
        return list;
    }

    @Override
    public ChannelExtractor getChannelExtractor(final ListLinkHandler linkHandler)
            throws ExtractionException {
        return new R34ChannelExtractor(this, linkHandler);
    }

    @Override
    public ChannelTabExtractor getChannelTabExtractor(final ListLinkHandler linkHandler)
            throws ExtractionException {
        return new R34ChannelTabExtractor(this, linkHandler);
    }

    @Override
    public PlaylistExtractor getPlaylistExtractor(final ListLinkHandler linkHandler)
            throws ExtractionException {
        throw new ExtractionException("Playlists are not supported");
    }

    @Override
    public StreamExtractor getStreamExtractor(final LinkHandler linkHandler)
            throws ExtractionException {
        return new R34StreamExtractor(this, linkHandler);
    }

    @Override
    public CommentsExtractor getCommentsExtractor(final ListLinkHandler linkHandler)
            throws ExtractionException {
        return new R34CommentsExtractor(this, linkHandler);
    }
}
