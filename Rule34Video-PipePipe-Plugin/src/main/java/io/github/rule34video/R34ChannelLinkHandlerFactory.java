package io.github.rule34video;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.search.filter.Filter;
import org.schabi.newpipe.extractor.search.filter.FilterGroup;
import org.schabi.newpipe.extractor.search.filter.FilterItem;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Creator/category/tag pages. The id is the kind and slug, for example {@code model/name},
 * {@code member/3945524}, {@code category/virt-a-mate} or {@code tag/daughter}.
 */
final class R34ChannelLinkHandlerFactory extends ListLinkHandlerFactory {
    private static final Pattern PATH = Pattern.compile(
            "rule34video\\.com/(models|members|categories|tags)/([^/?#]+)", Pattern.CASE_INSENSITIVE);

    static final String SORT_NEWEST = "Newest";
    static final String SORT_VIEWED = "Most viewed";
    static final String SORT_TOP_RATED = "Top rated";
    static final String SORT_LONGEST = "Longest";

    private final Filter sortFilter;

    R34ChannelLinkHandlerFactory() {
        final FilterGroup.Builder b = new FilterGroup.Builder();
        final int newest = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_NEWEST));
        final int viewed = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_VIEWED));
        final int rated = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_TOP_RATED));
        final int longest = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_LONGEST));
        sortFilter = new Filter.Builder(new FilterGroup[] {
                b.createSortGroup("sortby", true, new FilterItem[] {
                        b.getFilterForId(newest), b.getFilterForId(viewed),
                        b.getFilterForId(rated), b.getFilterForId(longest)
                })
        }).build();
    }

    @Override
    public Filter getAvailableSortFilter() {
        return sortFilter;
    }

    private static String kind(final String path) {
        switch (path.toLowerCase(java.util.Locale.ROOT)) {
            case "models": return "model";
            case "members": return "member";
            case "categories": return "category";
            case "tags": return "tag";
            default: return path.toLowerCase(java.util.Locale.ROOT);
        }
    }

    @Override
    public String getId(final String url) throws ParsingException {
        final Matcher m = PATH.matcher(url);
        if (!m.find()) {
            throw new ParsingException("Not a rule34video channel, category or tag url: " + url);
        }
        return kind(m.group(1)) + "/" + m.group(2);
    }

    @Override
    public String getUrl(final String id, final List<FilterItem> contentFilter,
                         final List<FilterItem> sortFilter) throws ParsingException {
        final int slash = id.indexOf('/');
        if (slash < 0) {
            throw new ParsingException("Bad channel id: " + id);
        }
        final String kind = id.substring(0, slash);
        final String slug = id.substring(slash + 1);
        switch (kind) {
            case "model":
                return R34Utils.BASE + "/models/" + slug + "/";
            case "member":
                return R34Utils.BASE + "/members/" + slug + "/videos/";
            case "category":
                return R34Utils.BASE + "/categories/" + slug + "/";
            case "tag":
                return R34Utils.BASE + "/tags/" + slug + "/";
            default:
                throw new ParsingException("Bad channel id: " + id);
        }
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        return PATH.matcher(url).find();
    }
}
