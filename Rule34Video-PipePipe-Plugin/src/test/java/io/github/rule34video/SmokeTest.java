package io.github.rule34video;

import org.schabi.newpipe.extractor.InfoItem;
import org.schabi.newpipe.extractor.ListExtractor;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.Page;
import org.schabi.newpipe.extractor.channel.ChannelExtractor;
import org.schabi.newpipe.extractor.channel.ChannelTabExtractor;
import org.schabi.newpipe.extractor.comments.CommentsExtractor;
import org.schabi.newpipe.extractor.comments.CommentsInfoItem;
import org.schabi.newpipe.extractor.downloader.CancellableCall;
import org.schabi.newpipe.extractor.downloader.Downloader;
import org.schabi.newpipe.extractor.downloader.Request;
import org.schabi.newpipe.extractor.downloader.Response;
import org.schabi.newpipe.extractor.kiosk.KioskExtractor;
import org.schabi.newpipe.extractor.kiosk.KioskList;
import org.schabi.newpipe.extractor.linkhandler.ChannelTabs;
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler;
import org.schabi.newpipe.extractor.linkhandler.SearchQueryHandler;
import org.schabi.newpipe.extractor.localization.DateWrapper;
import org.schabi.newpipe.extractor.plugin.PluginManifest;
import org.schabi.newpipe.extractor.search.SearchExtractor;
import org.schabi.newpipe.extractor.search.filter.Filter;
import org.schabi.newpipe.extractor.search.filter.FilterItem;
import org.schabi.newpipe.extractor.stream.StreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfoItem;
import org.schabi.newpipe.extractor.stream.VideoStream;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Live smoke test of the plugin extractors. Run with {@code gradlew smokeTest}. */
public final class SmokeTest {
    private static final String VIDEO_URL =
            "https://rule34video.com/video/4802045/asian-humiliation-parents-episode-giant-futa/";
    private static final String VIDEO_URL_2 =
            "https://rule34video.com/video/4631003/full-video-asian-humiliation/";

    private static int failures = 0;
    private static int checks = 0;

    private SmokeTest() {
    }

    private static final class TestDownloader extends Downloader {
        private final HttpClient client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .connectTimeout(Duration.ofSeconds(30)).build();

        @Override
        public Response execute(final Request request) throws IOException {
            try {
                final HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(request.url()))
                        .timeout(Duration.ofSeconds(90));
                if (request.headers() != null) {
                    for (final Map.Entry<String, List<String>> e : request.headers().entrySet()) {
                        final String name = e.getKey();
                        if (name.equalsIgnoreCase("Host") || name.equalsIgnoreCase("Content-Length")
                                || name.equalsIgnoreCase("Connection")) {
                            continue;
                        }
                        for (final String v : e.getValue()) {
                            try {
                                b.header(name, v);
                            } catch (final IllegalArgumentException ignored) {
                                // restricted header
                            }
                        }
                    }
                }
                final String method = request.httpMethod() == null ? "GET" : request.httpMethod();
                final byte[] data = request.dataToSend();
                if ("POST".equalsIgnoreCase(method) || "PUT".equalsIgnoreCase(method)) {
                    b.method(method, HttpRequest.BodyPublishers.ofByteArray(
                            data == null ? new byte[0] : data));
                } else if ("HEAD".equalsIgnoreCase(method)) {
                    b.method("HEAD", HttpRequest.BodyPublishers.noBody());
                } else {
                    b.method(method, HttpRequest.BodyPublishers.noBody());
                }
                final HttpResponse<byte[]> resp = client.send(b.build(),
                        HttpResponse.BodyHandlers.ofByteArray());
                final Map<String, List<String>> headers = new LinkedHashMap<>();
                resp.headers().map().forEach((k, v) -> headers.put(k, new ArrayList<>(v)));
                return new Response(resp.statusCode(), "", headers,
                        new String(resp.body(), StandardCharsets.UTF_8), resp.body(),
                        resp.uri().toString());
            } catch (final InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException(e);
            }
        }

        @Override
        public CancellableCall executeAsync(final Request request,
                                            final AsyncCallback callback) {
            throw new UnsupportedOperationException();
        }
    }

    private static void check(final boolean ok, final String message) {
        checks++;
        if (ok) {
            System.out.println("  ok   " + message);
        } else {
            failures++;
            System.out.println("  FAIL " + message);
        }
    }

    public static void main(final String[] args) throws Exception {
        NewPipe.init(new TestDownloader());
        final List<String> scenarios = Arrays.asList(args);
        final boolean all = scenarios.contains("all");
        final Rule34VideoService service = new Rule34VideoService(1000, null);
        System.out.println("service " + service.getServiceInfo().getName() + " id=" + service.getServiceId());

        if (all || scenarios.contains("manifest")) {
            scenario("manifest", () -> testManifest());
        }
        if (all || scenarios.contains("repo")) {
            scenario("repo", () -> testRepo());
        }
        if (all || scenarios.contains("links")) {
            scenario("links", () -> testLinks(service));
        }
        if (all || scenarios.contains("stream")) {
            scenario("stream", () -> testStream(service));
        }
        if (all || scenarios.contains("comments")) {
            scenario("comments", () -> testComments(service));
        }
        if (all || scenarios.contains("search")) {
            scenario("search", () -> testSearch(service));
        }
        if (all || scenarios.contains("kiosks")) {
            scenario("kiosks", () -> testKiosks(service));
        }
        if (all || scenarios.contains("channels")) {
            scenario("channels", () -> testChannels(service));
        }

        System.out.println();
        System.out.println("checks: " + checks + ", failures: " + failures);
        if (failures > 0) {
            System.exit(1);
        }
    }

    private interface Body {
        void run() throws Exception;
    }

    private static void scenario(final String name, final Body body) {
        System.out.println("\n=== " + name + " ===");
        try {
            body.run();
        } catch (final Throwable t) {
            failures++;
            System.out.println("  FAIL " + name + " threw " + t);
            t.printStackTrace(System.out);
        }
    }

    private static void testManifest() throws Exception {
        final String json = Files.readString(Path.of("src/main/resources/plugin.json"));
        final PluginManifest m = PluginManifest.parse(json);
        System.out.println("  pluginId=" + m.getPluginId() + " name=" + m.getName()
                + " version=" + m.getVersionName() + "/" + m.getVersionCode()
                + " api=" + m.getApiVersion() + " compatible=" + m.isApiCompatible()
                + " entry=" + m.getEntryClass() + " author=" + m.getAuthor()
                + " icon=" + m.getIcon() + " issueUrl=" + m.getIssueUrl());
        check("io.github.rule34video".equals(m.getPluginId()), "pluginId");
        check(m.isApiCompatible(), "api compatible");
        check(m.getTheme() != null, "theme present");
    }

    private static void testRepo() throws Exception {
        final Path repo = Path.of("build/repo");
        final Path index = repo.resolve("index.json");
        if (!Files.exists(index)) {
            System.out.println("  (no " + index + " yet; run publishRepo first)");
            return;
        }
        // Parse with the host's own repository reader.
        final var parsed = org.schabi.newpipe.extractor.plugin.PluginRepository.parse(
                "https://example.invalid/index.json", Files.readString(index));
        System.out.println("  repo name=" + parsed.getName() + " plugins=" + parsed.getPlugins().size());
        boolean found = false;
        for (final var e : parsed.getPlugins()) {
            System.out.println("  entry " + e.getPluginId() + " pkg=" + e.getPackageUrl()
                    + " nsfw=" + e.isNsfw() + " compatible=" + e.isApiCompatible()
                    + " sha256=" + e.getSha256().substring(0, 12));
            if ("io.github.rule34video".equals(e.getPluginId())) {
                found = true;
                check(e.isNsfw(), "published entry is marked nsfw");
                check(e.isApiCompatible(), "published entry api compatible");
                final File pkg = repo.resolve(e.getPackageUrl().substring(
                        e.getPackageUrl().lastIndexOf('/') + 1)).toFile();
                org.schabi.newpipe.extractor.plugin.PluginPackage.verify(
                        pkg, e.getSha256(), e.getSignature(), e.getPublicKey());
                check(true, "package signature verifies with the host verifier");
                final var m = org.schabi.newpipe.extractor.plugin.PluginPackage.readManifest(pkg);
                final byte[] icon = org.schabi.newpipe.extractor.plugin.PluginPackage.readIcon(pkg, m);
                System.out.println("  package manifest " + m.getPluginId() + " " + m.getVersionName()
                        + " icon=" + icon.length + " bytes");
                check(icon.length > 0, "icon readable from package");
                check("Rule34Video".equals(m.getName()) && m.isApiCompatible(), "manifest reads back");
            }
        }
        check(found, "published repo contains io.github.rule34video");
    }

    private static void testLinks(final Rule34VideoService service) throws Exception {
        final var stream = service.getStreamLHFactory();
        check("4802045".equals(stream.getId(VIDEO_URL)), "stream id from slug url");
        check("4802045".equals(stream.getId("https://rule34video.com/embed/4802045")), "stream id from embed");
        check("4802045".equals(stream.getId("https://rule34video.com/video/4802045/")), "stream id short");
        System.out.println("  stream url: " + stream.getUrl("4802045"));
        check(!stream.onAcceptUrl("https://rule34video.com/models/futageneration/"), "stream rejects model url");

        final var channels = service.getChannelLHFactory();
        for (final String u : new String[] {
                "https://rule34video.com/models/futageneration/",
                "https://rule34video.com/models/futageneration/?sort_by=video_viewed",
                "https://rule34video.com/categories/virt-a-mate/",
                "https://rule34video.com/tags/daughter/",
                "https://rule34video.com/members/3945524/",
                "https://rule34video.com/members/3945524/videos/"}) {
            final String id = channels.getId(u);
            System.out.println("  " + u + " -> " + id + " -> " + channels.getUrl(id, Collections.emptyList(), null));
            check(channels.onAcceptUrl(u), "channel accepts " + u);
        }
        check(!channels.onAcceptUrl("https://rule34video.com/models/"), "channel rejects models directory");
        check(!channels.onAcceptUrl("https://rule34video.com/categories/?from=2"), "channel rejects categories directory");

        final KioskList kl = service.getKioskList();
        System.out.println("  kiosks: " + kl.getAvailableKiosks() + " default=" + kl.getDefaultKioskId());
        for (final String id : kl.getAvailableKiosks()) {
            final ListLinkHandler lh = kl.getListLinkHandlerFactoryByType(id).fromId(id);
            System.out.println("  kiosk " + id + " -> " + lh.getUrl());
        }
        final var kioskFactory = kl.getListLinkHandlerFactoryByType("Newest");
        check("Newest".equals(kioskFactory.getId("https://rule34video.com/latest-updates/?from=2")), "kiosk newest id");
        check("Most viewed".equals(kioskFactory.getId("https://rule34video.com/most-popular/")), "kiosk popular id");
        check("Top rated".equals(kioskFactory.getId("https://rule34video.com/top-rated/")), "kiosk top id");
        check("Categories".equals(kioskFactory.getId("https://rule34video.com/categories/?from=2")), "kiosk categories id");
        check("Artists".equals(kioskFactory.getId("https://rule34video.com/models/2/")), "kiosk artists id");
        check(!kioskFactory.onAcceptUrl("https://rule34video.com/categories/virt-a-mate/"), "kiosk rejects category page");

        final SearchQueryHandler qh = service.getSearchQHFactory().fromQuery("test");
        System.out.println("  search url: " + qh.getUrl() + " query=" + qh.getSearchString());
        final SearchQueryHandler qh2 = service.getSearchQHFactory().fromQuery("test",
                Collections.emptyList(),
                Collections.singletonList(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, "Most viewed")));
        System.out.println("  search sorted url: " + qh2.getUrl());
        check(qh2.getUrl().contains("sort_by=video_viewed"), "search sort filter in url");

        final ListLinkHandler comments = service.getCommentsLHFactory().fromUrl(VIDEO_URL);
        System.out.println("  comments id=" + comments.getId() + " url=" + comments.getUrl());
    }

    private static void printStreamItem(final String prefix, final InfoItem item) {
        if (item instanceof StreamInfoItem) {
            final StreamInfoItem s = (StreamInfoItem) item;
            final DateWrapper d = s.getUploadDate();
            System.out.println("  " + prefix + s.getName() + " | " + s.getUrl() + " | dur=" + s.getDuration()
                    + " views=" + s.getViewCount() + " date=" + s.getTextualUploadDate()
                    + (d == null ? "" : " (" + d.offsetDateTime().toLocalDate() + ")")
                    + " uploader='" + s.getUploaderName() + "' thumb=" + s.getThumbnailUrl());
        } else {
            System.out.println("  " + prefix + item.getClass().getSimpleName() + " " + item.getName()
                    + " | " + item.getUrl() + " | thumb=" + item.getThumbnailUrl());
        }
    }

    private static void testStream(final Rule34VideoService service) throws Exception {
        final StreamExtractor ex = service.getStreamExtractor(VIDEO_URL);
        ex.fetchPage();
        System.out.println("  name=" + ex.getName());
        System.out.println("  uploader=" + ex.getUploaderName() + " url=" + ex.getUploaderUrl()
                + " avatar=" + ex.getUploaderAvatarUrl() + " verified=" + ex.isUploaderVerified());
        System.out.println("  views=" + ex.getViewCount() + " likes=" + ex.getLikeCount()
                + " dislikes=" + ex.getDislikeCount() + " length=" + ex.getLength()
                + " date=" + ex.getTextualUploadDate() + " age=" + ex.getAgeLimit());
        System.out.println("  category='" + ex.getCategory() + "' tags=" + ex.getTags().size()
                + " " + ex.getTags().subList(0, Math.min(5, ex.getTags().size())));
        System.out.println("  description=" + ex.getDescription().getContent().replace("\n", "\\n"));
        System.out.println("  thumbnails=" + ex.getThumbnails().stream().map(i -> i.getUrl()).toList());
        check(ex.getName() != null && !ex.getName().isEmpty(), "name present");
        check(ex.getUploaderName() != null && !ex.getUploaderName().isEmpty(), "uploader name");
        check(ex.getViewCount() > 0, "views > 0");
        check(ex.getLength() > 0, "length > 0");
        check(!ex.getTags().isEmpty(), "tags present");
        check(!ex.getCategory().isEmpty(), "category present");

        final List<VideoStream> streams = ex.getVideoStreams();
        check(!streams.isEmpty(), "video streams present");
        for (final VideoStream v : streams) {
            System.out.println("  stream " + v.getResolution() + " h=" + v.getHeight() + " w=" + v.getWidth()
                    + " id=" + v.getId() + " delivery=" + v.getDeliveryMethod() + " url=" + v.getContent());
            check(v.getContent().startsWith("http"), "stream url absolute " + v.getResolution());
        }
        final VideoStream best = streams.get(0);
        final Map<String, List<String>> h = new LinkedHashMap<>();
        for (final Map.Entry<String, String> e : best.getRequestHeaders().entrySet()) {
            h.put(e.getKey(), Collections.singletonList(e.getValue()));
        }
        final Response head = NewPipe.getDownloader().head(best.getContent(), h);
        System.out.println("  HEAD best stream -> " + head.responseCode() + " type="
                + head.getHeader("content-type") + " length=" + head.getHeader("content-length"));
        check(head.responseCode() == 200, "best stream URL answers 200");

        final var rel = ex.getRelatedStreams();
        System.out.println("  related count=" + rel.getItems().size() + " errors=" + rel.getErrors().size());
        for (int i = 0; i < Math.min(2, rel.getItems().size()); i++) {
            printStreamItem("rel: ", rel.getItems().get(i));
        }
        check(!rel.getItems().isEmpty(), "related items present");

        // A URL without the slug must resolve as well (the app stores only the id).
        final String shortUrl = service.getStreamLHFactory().getUrl(ex.getId());
        final StreamExtractor ex2 = service.getStreamExtractor(shortUrl);
        ex2.fetchPage();
        check(ex.getName().equals(ex2.getName()), "short url resolves to same video: " + shortUrl);
    }

    private static void testComments(final Rule34VideoService service) throws Exception {
        for (final String url : new String[] {VIDEO_URL, VIDEO_URL_2}) {
            final CommentsExtractor ce = service.getCommentsExtractor(
                    service.getCommentsLHFactory().fromUrl(url));
            ce.fetchPage();
            final ListExtractor.InfoItemsPage<CommentsInfoItem> page = ce.getInitialPage();
            System.out.println("  " + url + " -> comments=" + page.getItems().size()
                    + " errors=" + page.getErrors().size() + " next=" + page.hasNextPage());
            for (int i = 0; i < Math.min(3, page.getItems().size()); i++) {
                final CommentsInfoItem c = page.getItems().get(i);
                System.out.println("    #" + c.getCommentId() + " " + c.getUploaderName() + " ("
                        + c.getUploaderUrl() + ") " + c.getTextualUploadDate() + ": "
                        + c.getCommentText().getContent().replace("\n", "\\n")
                        + " url=" + c.getUrl());
            }
            if (url.equals(VIDEO_URL_2)) {
                check(!page.getItems().isEmpty(), "comment present on older video");
            }
        }
    }

    private static void testSearch(final Rule34VideoService service) throws Exception {
        final List<FilterItem> sorts = Arrays.asList(
                new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, "Most relevant"),
                new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, "Most viewed"));
        for (final FilterItem sort : sorts) {
            final SearchQueryHandler qh = service.getSearchQHFactory().fromQuery("test",
                    Collections.emptyList(), Collections.singletonList(sort));
            System.out.println("  [" + sort.getName() + "] url=" + qh.getUrl());
            final SearchExtractor se = service.getSearchExtractor(qh);
            se.fetchPage();
            check("test".equals(se.getSearchString()), "search string");
            final ListExtractor.InfoItemsPage<InfoItem> p = se.getInitialPage();
            System.out.println("  results=" + p.getItems().size() + " errors=" + p.getErrors().size()
                    + " next=" + (p.hasNextPage() ? p.getNextPage().getUrl() : "-"));
            check(p.getItems().size() > 5, "search has results");
            for (int i = 0; i < Math.min(2, p.getItems().size()); i++) {
                printStreamItem("hit: ", p.getItems().get(i));
            }
            if (p.hasNextPage()) {
                final ListExtractor.InfoItemsPage<InfoItem> p2 = se.getPage(p.getNextPage());
                System.out.println("  page2 results=" + p2.getItems().size()
                        + " errors=" + p2.getErrors().size());
                check(p2.getItems().size() > 5, "search page 2 has results");
                printStreamItem("p2: ", p2.getItems().get(0));
            }
        }
    }

    private static void testKiosks(final Rule34VideoService service) throws Exception {
        final KioskList kl = service.getKioskList();
        for (final String id : kl.getAvailableKiosks()) {
            final KioskExtractor ke = kl.getExtractorById(id, null);
            ke.fetchPage();
            System.out.println("  [" + id + "] name=" + ke.getName() + " url=" + ke.getUrl());
            final ListExtractor.InfoItemsPage<? extends InfoItem> p = ke.getInitialPage();
            System.out.println("    items=" + p.getItems().size() + " errors=" + p.getErrors().size()
                    + " next=" + (p.hasNextPage() ? p.getNextPage().getUrl() : "-"));
            for (final Object e : p.getErrors()) {
                System.out.println("    ERR " + e);
            }
            check(p.getItems().size() >= 10, id + " first page has items");
            for (int i = 0; i < Math.min(2, p.getItems().size()); i++) {
                printStreamItem("k: ", p.getItems().get(i));
            }
            if (p.hasNextPage()) {
                final ListExtractor.InfoItemsPage<? extends InfoItem> p2 = ke.getPage(p.getNextPage());
                System.out.println("    page2 items=" + p2.getItems().size() + " errors=" + p2.getErrors().size());
                check(p2.getItems().size() >= 10, id + " page 2 has items");
                printStreamItem("k2: ", p2.getItems().get(0));
            }
        }
    }

    private static void testChannels(final Rule34VideoService service) throws Exception {
        final String[] urls = {
                "https://rule34video.com/models/futageneration/",
                "https://rule34video.com/categories/virt-a-mate/",
                "https://rule34video.com/tags/daughter/",
                "https://rule34video.com/members/3945524/videos/"
        };
        for (final String url : urls) {
            final ChannelExtractor ce = service.getChannelExtractor(
                    service.getChannelLHFactory().fromUrl(url));
            ce.fetchPage();
            System.out.println("  " + url + " id=" + ce.getId());
            System.out.println("    name=" + ce.getName() + " verified=" + ce.isVerified()
                    + " avatar=" + ce.getAvatarUrl() + " banner=" + ce.getBannerUrl()
                    + " desc=" + ce.getDescription() + " tabs=" + ce.getTabs().size()
                    + " firstTab=" + ce.getTabs().get(0).getUrl());
            check(ce.getName() != null && !ce.getName().isEmpty() && !ce.getName().equals(ce.getId()),
                    "channel name resolved");
            final ListExtractor.InfoItemsPage<StreamInfoItem> p = ce.getInitialPage();
            System.out.println("    items=" + p.getItems().size() + " errors=" + p.getErrors().size()
                    + " next=" + (p.hasNextPage() ? p.getNextPage().getUrl() : "-"));
            for (final Object e : p.getErrors()) {
                System.out.println("    ERR " + e);
            }
            check(p.getItems().size() >= 10, "channel first page has items");
            printStreamItem("c: ", p.getItems().get(0));
            if (p.hasNextPage()) {
                final ListExtractor.InfoItemsPage<StreamInfoItem> p2 = ce.getPage(p.getNextPage());
                System.out.println("    page2 items=" + p2.getItems().size() + " errors=" + p2.getErrors().size());
                check(p2.getItems().size() >= 10, "channel page 2 has items");
                printStreamItem("c2: ", p2.getItems().get(0));
            }
        }

        // The Videos tab with a chosen sort (as the app requests it from the channel page).
        final ListLinkHandler tabLh = service.getChannelTabLHFactory().fromQuery(
                "category/virt-a-mate",
                Collections.singletonList(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, ChannelTabs.VIDEOS)),
                Collections.singletonList(new FilterItem(Filter.ITEM_IDENTIFIER_UNKNOWN, "Most viewed")));
        System.out.println("  tab handler id=" + tabLh.getId() + " url=" + tabLh.getUrl()
                + " sort=" + tabLh.getSortFilter().get(0).getName());
        final ChannelTabExtractor cte = service.getChannelTabExtractor(tabLh);
        cte.fetchPage();
        final ListExtractor.InfoItemsPage<InfoItem> tp = cte.getInitialPage();
        System.out.println("  tab items=" + tp.getItems().size() + " errors=" + tp.getErrors().size()
                + " next=" + (tp.hasNextPage() ? tp.getNextPage().getUrl() : "-"));
        check(tp.getItems().size() >= 10, "channel tab has items");
        printStreamItem("tab: ", tp.getItems().get(0));
        if (tp.hasNextPage()) {
            final ListExtractor.InfoItemsPage<InfoItem> tp2 = cte.getPage(tp.getNextPage());
            System.out.println("  tab page2 items=" + tp2.getItems().size());
        }
    }
}
