package io.github.rule34video;

import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandlerFactory;
import org.schabi.newpipe.extractor.search.filter.Filter;
import org.schabi.newpipe.extractor.search.filter.FilterGroup;
import org.schabi.newpipe.extractor.search.filter.FilterItem;

import java.util.List;

/** Word search with the site's sort options. */
final class R34SearchQueryHandlerFactory extends SearchQueryHandlerFactory {
    static final String SORT_RELEVANT = "Most relevant";
    static final String SORT_NEWEST = "Newest";
    static final String SORT_VIEWED = "Most viewed";
    static final String SORT_TOP_RATED = "Top rated";
    static final String SORT_LONGEST = "Longest";
    static final String SORT_RANDOM = "Random";

    private final Filter sortFilter;

    R34SearchQueryHandlerFactory() {
        final FilterGroup.Builder b = new FilterGroup.Builder();
        final int relevant = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_RELEVANT));
        final int newest = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_NEWEST));
        final int viewed = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_VIEWED));
        final int rated = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_TOP_RATED));
        final int longest = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_LONGEST));
        final int random = b.addSortItem(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, SORT_RANDOM));
        sortFilter = new Filter.Builder(new FilterGroup[] {
                b.createSortGroup("sortby", true, new FilterItem[] {
                        b.getFilterForId(relevant), b.getFilterForId(newest), b.getFilterForId(viewed),
                        b.getFilterForId(rated), b.getFilterForId(longest), b.getFilterForId(random)
                })
        }).build();
    }

    @Override
    public Filter getAvailableSortFilter() {
        return sortFilter;
    }

    static String sortCode(final String name) {
        if (name == null) {
            return "";
        }
        switch (name) {
            case SORT_NEWEST: return "post_date";
            case SORT_VIEWED: return "video_viewed";
            case SORT_TOP_RATED: return "rating";
            case SORT_LONGEST: return "duration";
            case SORT_RANDOM: return "pseudo_rand";
            default: return "";
        }
    }

    static String sortName(final List<FilterItem> sortFilter) {
        return sortFilter == null || sortFilter.isEmpty() || sortFilter.get(0) == null
                ? "" : sortFilter.get(0).getName();
    }

    static String buildUrl(final String query, final String sortCode, final int page) {
        final StringBuilder sb = new StringBuilder(R34Utils.BASE).append("/search/?q=")
                .append(R34Utils.urlEncode(query == null ? "" : query.trim()));
        if (sortCode != null && !sortCode.isEmpty()) {
            sb.append("&sort_by=").append(sortCode);
        }
        if (page > 1) {
            sb.append("&from_videos=").append(page);
        }
        return sb.toString();
    }

    @Override
    public String getUrl(final String query, final List<FilterItem> contentFilter,
                         final List<FilterItem> sortFilter) {
        return buildUrl(query, sortCode(sortName(sortFilter)), 1);
    }

    @Override
    public String getSearchString(final String url) {
        return R34Utils.param(url, "q");
    }
}
