package io.github.rule34video;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.search.filter.FilterItem;

import java.util.List;

/** Comments belong to a video; the id is the video's numeric id. */
final class R34CommentsLinkHandlerFactory extends ListLinkHandlerFactory {
    @Override
    public String getId(final String url) throws ParsingException {
        final String id = R34Utils.videoId(url);
        if (id.isEmpty()) {
            throw new ParsingException("No video id in " + url);
        }
        return id;
    }

    @Override
    public String getUrl(final String id, final List<FilterItem> contentFilter,
                         final List<FilterItem> sortFilter) throws ParsingException {
        if (!id.matches("\\d+")) {
            throw new ParsingException("Not a video id: " + id);
        }
        return R34Utils.BASE + "/video/" + id + "/x/";
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        return url.toLowerCase().contains("rule34video.com/") && !R34Utils.videoId(url).isEmpty();
    }
}
