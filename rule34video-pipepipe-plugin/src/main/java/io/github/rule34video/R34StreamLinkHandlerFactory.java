package io.github.rule34video;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.LinkHandlerFactory;

/** Accepts /video/&lt;id&gt;/&lt;slug&gt;/, /video/&lt;id&gt;/ and /embed/&lt;id&gt; links. */
final class R34StreamLinkHandlerFactory extends LinkHandlerFactory {
    @Override
    public String getId(final String url) throws ParsingException {
        final String id = R34Utils.videoId(url);
        if (id.isEmpty()) {
            throw new ParsingException("No video id in " + url);
        }
        return id;
    }

    @Override
    public String getUrl(final String id) throws ParsingException {
        if (!id.matches("\\d+")) {
            throw new ParsingException("Not a video id: " + id);
        }
        // The site resolves the numeric address and redirects to the slugged page.
        return R34Utils.BASE + "/video/" + id + "/x/";
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        return url.toLowerCase().contains("rule34video.com/") && !R34Utils.videoId(url).isEmpty();
    }
}
