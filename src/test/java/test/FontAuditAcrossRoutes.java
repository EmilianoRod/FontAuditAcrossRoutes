package test;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class FontAuditAcrossRoutes{







    // ====== CONFIG ======
    static final String BASE_URL = System.getProperty("BASE_URL", "https://www.earthstaging.com");

    // Headings must use Source Serif 4; Body must use Hanken Grotesk
    static final String EXPECT_HEADING = "source serif 4";
    static final String EXPECT_BODY    = "hanken grotesk";

    // Common selectors
    static final List<String> HEADING_SELECTORS = List.of(
            "h1","h2","h3","h4","h5","h6",
            ".article-title",".card-title",
            // Title links should also be the heading font:
            "h1 a","h2 a","h3 a","h4 a","h5 a","h6 a",
            ".article-title a",".card-title a"
    );

    static final List<String> BODY_SELECTORS = List.of(
            "p","li","small","figcaption","label",
            "a:not(h1 a):not(h2 a):not(h3 a):not(h4 a):not(h5 a):not(h6 a):not(.article-title a):not(.card-title a)",
            "button",".btn","input","textarea","select"
    );

    // ====== ROUTES ======
    static final List<String> ROUTES = List.of(
            // Main Pages
            "/", "/404", "/not-found",
            // Main Content
            "/about","/contact","/news","/earthpedia","/earthsnap","/ads-test",
            // Encyclopedia (add concrete samples for dynamic)
            "/plant-encyclopedia",
            "/plant-encyclopedia/angiosperms",
            "/plant-encyclopedia/angiosperms/rosaceae",
            "/plant-encyclopedia/angiosperms/rosaceae/rose/en",
            "/animal-encyclopedia",
            "/animal-encyclopedia/mammals",
            "/animal-encyclopedia/mammals/felidae",
            "/animal-encyclopedia/mammals/felidae/lion/en",
            // Video
            "/video",
            "/video/amazing-nature-documentary",   // sample
            "/video/page/1",
            "/video-category/wildlife",
            "/video-category/wildlife/1",
            // Images & Gallery
            "/image",
            "/image/beautiful-landscape",
            "/image/page/1",
            "/image-gallery",
            "/image-gallery/page/1",
            "/gallery/nature-photography",
            "/gallery/nature-photography/1",
            "/gallery/infinite/wildlife",
            "/gallery/show/landscapes",
            "/gallery/show/landscapes/1",
            // News
            "/news/climate-change-report",
            "/news-category/environment",
            "/news-category/environment/page/1",
            "/news-category/infinite/environment",
            // Earthpedia Articles
            "/earthpedia-articles",
            "/earthpedia-articles/ecosystem-balance",
            "/earthpedia-articles-category/ecology",
            "/earthpedia-articles-category/ecology/page/1",
            // Endangered species
            "/endangered-species/giant-panda",
            "/endangered-species-category/endangered-animals",
            "/endangered-species-category/endangered-plants",
            "/endangered-species-category/endangered-animals/page/1",
            "/endangered-species-category/endangered-plants/page/1",
            // Author
            "/author/john-doe",
            // Take action
            "/take-action-save-earth",
            "/take-action-save-earth/page/1",
            // Store
            "/store",
            "/store/page/1",
            // Subscription & Staff
            "/subscribe",
            "/staff",
            // Search
            "/search-results?q=test",
            // Legal
            "/privacy-policy",
            "/terms-of-service",
            "/earthsnap-inc-privacy-policy",
            "/earthsnap-inc-terms-of-service"
    );

    WebDriver driver;

    public static void main(String[] args) {
        new FontAuditAcrossRoutes().run();
    }

    void run() {


        // 1) options & timeouts
        ChromeOptions options = new ChromeOptions();
//        options.addArguments("--headless=new","--window-size=1440,900","--disable-gpu","--no-sandbox");
        options.addArguments("--window-size=1440,900","--disable-gpu","--no-sandbox");
// pretend to be a real browser a bit more
        options.addArguments(
                "--disable-blink-features=AutomationControlled",
                "--user-agent=Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/119.0.0.0 Safari/537.36"
        );
// don't wait for every subresource (ads) to load
        options.setPageLoadStrategy(org.openqa.selenium.PageLoadStrategy.EAGER);

        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(0));           // prefer explicit waits
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(20));
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(20));



        List<String> failures = new ArrayList<>();

        try {
// 3) route loop with guardrails
            for (String route : ROUTES) {
                String url = BASE_URL + route;
                long t0 = System.currentTimeMillis();
                System.out.println("\n=== GET " + url + " ===");

                try {
                    driver.navigate().to(url);                 // use navigate with EAGER strategy
                    waitForDomReady(Duration.ofSeconds(8));    // bounded
                    waitForFonts(Duration.ofSeconds(6));       // bounded

                    failures.addAll(checkSelectors("HEADING", HEADING_SELECTORS, EXPECT_HEADING));
                    failures.addAll(checkSelectors("BODY", BODY_SELECTORS, EXPECT_BODY));

                    System.out.println("✓ done in " + (System.currentTimeMillis()-t0) + "ms");
                } catch (org.openqa.selenium.TimeoutException te) {
                    String msg = "[TIMEOUT] " + url + " — " + te.getMessage();
                    System.out.println(msg);
                    failures.add(msg);                         // keep going
                } catch (Exception e) {
                    String msg = "[ERROR] " + url + " — " + e.getClass().getSimpleName() + ": " + e.getMessage();
                    System.out.println(msg);
                    failures.add(msg);                         // keep going
                }
            }


            // Summary
            if (failures.isEmpty()) {
                System.out.println("\n✅ Font audit passed for all routes and selectors.");
            } else {
                System.out.println("\n❌ Font mismatches found:");
                failures.forEach(System.out::println);
                throw new AssertionError("Font audit found " + failures.size() + " mismatches. See log above.");
            }

        } finally {
            if (driver != null) driver.quit();
        }
    }

    List<String> checkSelectors(String group, List<String> selectors, String expectedFamily) {
        List<String> mismatches = new ArrayList<>();
        for (String css : selectors) {
            List<WebElement> nodes = driver.findElements(By.cssSelector(css));
            if (nodes.isEmpty()) {
                System.out.printf("• %s [%s] — no elements (skipped)%n", group, css);
                continue;
            }

            int localFails = 0;
            for (WebElement el : nodes) {
                String fam = getComputedFontFamily(el);
                if (!familyMatches(fam, expectedFamily)) {
                    localFails++;
                    mismatches.add(String.format(
                            "[%s] %s → computed='%s' (expected begins with '%s') | node=%s",
                            group, css, fam, expectedFamily, safeNodePreview(el)
                    ));
                }
            }
            if (localFails == 0) {
                System.out.printf("✔ %s [%s] (%d)%n", group, css, nodes.size());
            } else {
                System.out.printf("✖ %s [%s] — %d/%d mismatches%n", group, css, localFails, nodes.size());
            }
        }
        return mismatches;
    }

    String getComputedFontFamily(WebElement el)  {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        String fam = (String) js.executeScript(
                "return window.getComputedStyle(arguments[0]).fontFamily;", el
        );
        return fam != null ? fam : "";
    }

    boolean familyMatches(String computed, String expectedPrimary) {
        // Normalize: remove quotes, lowercase, trim; allow stacks ("Foo","Bar",serif)
        String norm = computed.replace("\"", "")
                .replace("'", "")
                .toLowerCase(Locale.ROOT)
                .trim();
        // Accept if the FIRST family in the stack starts with expectedPrimary
        String first = norm.split(",")[0].trim();
        return first.startsWith(expectedPrimary);
    }

    // 4) make mismatch logs shorter (optional)
    String safeNodePreview(WebElement el) {
        try {
            String tag = el.getTagName();
            String cls = Optional.ofNullable(el.getAttribute("class")).orElse("").replaceAll("\\s+"," ").trim();
            String txt = Optional.ofNullable(el.getText()).orElse("").replaceAll("\\s+"," ").trim();
            if (txt.length() > 60) txt = txt.substring(0,60) + "…";
            if (cls.length() > 80) cls = cls.substring(0,80) + "…";
            return "<" + tag + (cls.isBlank() ? "" : " class='" + cls + "'") + "> \"" + txt + "\"";
        } catch (Exception e) { return "<node>"; }
    }

    void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException ignored) {}
    }

    // 2) helpers: bounded waits
    void waitForDomReady(Duration timeout) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        long end = System.currentTimeMillis() + timeout.toMillis();
        while (System.currentTimeMillis() < end) {
            try {
                String state = (String) js.executeScript("return document.readyState");
                if ("interactive".equals(state) || "complete".equals(state)) return;
            } catch (Exception ignored) {}
            sleep(150);
        }
    }

    void waitForFonts(Duration timeout) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        try {
            js.executeAsyncScript(
                    "const cb = arguments[arguments.length-1];" +
                            "if (document.fonts && document.fonts.ready) {" +
                            "  Promise.race([document.fonts.ready, new Promise(r=>setTimeout(r, " + 5000 + "))]).then(()=>cb());" +
                            "} else { cb(); }"
            );
        } catch (Exception ignored) { /* continue anyway */ }
    }

}