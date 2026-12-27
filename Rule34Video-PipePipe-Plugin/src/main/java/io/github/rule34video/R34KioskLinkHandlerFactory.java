package io.github.rule34video;

import org.schabi.newpipe.extractor.exceptions.ParsingException;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandlerFactory;
import org.schabi.newpipe.extractor.search.filter.FilterItem;

import java.util.List;
import java.util.regex.Pattern;

/** Maps kiosk ids to site paths and back. */
final class R34KioskLinkHandlerFactory extends ListLinkHandlerFactory {
    static final String NEWEST = "Newest";
    static final String MOST_VIEWED = "Most viewed";
    static final String TOP_RATED = "Top rated";
    static final String CATEGORIES = "Categories";
    static final String ARTISTS = "Artists";
    static final String[] KIOSKS = {NEWEST, MOST_VIEWED, TOP_RATED, CATEGORIES, ARTISTS};

    private static final Pattern CATEGORIES_PATH =
            Pattern.compile("https?://(?:www\\.)?rule34video\\.com/categories(?:/\\d+)?/?(?:[?#].*)?$");
    private static final Pattern ARTISTS_PATH =
            Pattern.compile("https?://(?:www\\.)?rule34video\\.com/models(?:/\\d+)?/?(?:[?#].*)?$");
    private static final Pattern NEWEST_PATH =
            Pattern.compile("https?://(?:www\\.)?rule34video\\.com/latest-updates/?(?:\\d+/?)?(?:[?#].*)?$");
    private static final Pattern POPULAR_PATH =
            Pattern.compile("https?://(?:www\\.)?rule34video\\.com/most-popular/?(?:\\d+/?)?(?:[?#].*)?$");
    private static final Pattern TOP_PATH =
            Pattern.compile("https?://(?:www\\.)?rule34video\\.com/top-rated/?(?:\\d+/?)?(?:[?#].*)?$");

    static boolean isDirectory(final String id) {
        return CATEGORIES.equals(id) || ARTISTS.equals(id);
    }

    @Override
    public String getId(final String url) {
        if (CATEGORIES_PATH.matcher(url).matches()) {
            return CATEGORIES;
        }
        if (ARTISTS_PATH.matcher(url).matches()) {
            return ARTISTS;
        }
        if (POPULAR_PATH.matcher(url).matches()) {
            return MOST_VIEWED;
        }
        if (TOP_PATH.matcher(url).matches()) {
            return TOP_RATED;
        }
        return NEWEST;
    }

    @Override
    public String getUrl(final String id, final List<FilterItem> contentFilter,
                         final List<FilterItem> sortFilter) {
        switch (id) {
            case MOST_VIEWED: return R34Utils.BASE + "/most-popular/";
            case TOP_RATED: return R34Utils.BASE + "/top-rated/";
            case CATEGORIES: return R34Utils.BASE + "/categories/";
            case ARTISTS: return R34Utils.BASE + "/models/";
            default: return R34Utils.BASE + "/latest-updates/";
        }
    }

    @Override
    public boolean onAcceptUrl(final String url) {
        return NEWEST_PATH.matcher(url).matches()
                || POPULAR_PATH.matcher(url).matches()
                || TOP_PATH.matcher(url).matches()
                || CATEGORIES_PATH.matcher(url).matches()
                || ARTISTS_PATH.matcher(url).matches();
    }
}
