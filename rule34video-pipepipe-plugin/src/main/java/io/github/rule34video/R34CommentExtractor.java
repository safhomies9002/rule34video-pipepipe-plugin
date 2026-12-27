package io.github.rule34video;

import org.jsoup.nodes.Element;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.comments.CommentsInfoItemExtractor;
import org.schabi.newpipe.extractor.stream.Description;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/** One comment of a video page's comment list. */
final class R34CommentExtractor implements CommentsInfoItemExtractor {
    private final Element block;
    private final String videoUrl;

    R34CommentExtractor(final Element block, final String videoUrl) {
        this.block = block;
        this.videoUrl = videoUrl;
    }

    private Element info() {
        final Element i = block.selectFirst(".comment-info");
        return i == null ? block : i;
    }

    @Override
    public String getName() {
        final Element a = info().selectFirst(".inner a[href*=/members/], a[href*=/members/]");
        return a == null ? "" : a.text().trim();
    }

    @Override
    public String getCommentId() {
        return block.attr("data-comment-id").trim();
    }

    @Override
    public String getUrl() {
        final String id = getCommentId();
        return id.isEmpty() ? videoUrl : videoUrl + "#" + id;
    }

    @Override
    public int getLikeCount() {
        return 0;
    }

    @Override
    public Description getCommentText() {
        final Element t = block.selectFirst(".coment-text, .comment-text");
        if (t == null) {
            return new Description("", Description.PLAIN_TEXT);
        }
        String html = t.html();
        html = html.replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p\\s*>", "\n")
                .replaceAll("(?i)<[^>]+>", "");
        final String text = org.jsoup.parser.Parser.unescapeEntities(html, false)
                .replace("\r\n", "\n").replace('\u00a0', ' ').trim();
        return new Description(text, Description.PLAIN_TEXT);
    }

    @Override
    public String getTextualUploadDate() {
        final Element d = block.selectFirst(".date span, .date");
        return d == null ? "" : d.text().trim();
    }

    @Override
    public String getUploaderUrl() {
        final Element a = info().selectFirst(".inner a[href*=/members/], a[href*=/members/]");
        return a == null ? "" : a.absUrl("href");
    }

    @Override
    public String getUploaderId() {
        return getUploaderName();
    }

    @Nonnull
    @Override
    public String getUploaderName() {
        return getName();
    }

    @Nullable
    @Override
    public String getUploaderAvatarUrl() {
        final Element img = block.selectFirst(".user-logo img, img");
        final String u = R34Utils.imageUrl(img);
        return u == null ? "" : u;
    }

    @Nullable
    @Override
    public String getThumbnailUrl() {
        return getUploaderAvatarUrl();
    }

    @Override
    public boolean isUploaderVerified() {
        return block.selectFirst(".verified-status, .custom-verified") != null;
    }

    @Override
    public int getReplyCount() {
        return 0;
    }

    @Nullable
    @Override
    public Page getReplies() {
        return null;
    }
}
