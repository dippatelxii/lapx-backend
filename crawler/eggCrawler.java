package newegg.caCrawler;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.FluentWait;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class eggCrawler {

    // Base Category URL
    private static final String CATEGORY_URL = "https://www.newegg.ca/Laptops-Notebooks/SubCategory/ID-32";
    
    // Maximize items per page to reduce total HTTP round-trips (Options: 36, 60, 96)
    private static final int PAGE_SIZE = 96; 
    
    private static final int THREAD_COUNT = 6;

    private static PrintWriter csvWriter;
    private static final AtomicInteger completedPages = new AtomicInteger(0);
    private static final Set<WebDriver> activeDrivers = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private static final ThreadLocal<WebDriver> threadDriver = ThreadLocal.withInitial(eggCrawler::createMaxSpeedDriver);

    private static final String FAST_EXTRACT_JS = 
        "var cards = document.querySelectorAll('.item-cells-wrap .item-cell');" +
        "var results = [];" +
        "for (var i = 0; i < cards.length; i++) {" +
        "    var card = cards[i];" +
        "    var titleElem = card.querySelector('.item-title');" +
        "    if (!titleElem) continue;" +
        "    var title = titleElem.innerText.replace(/\"/g, '\"\"');" +
        "    var priceElem = card.querySelector('.price-current');" +
        "    var price = priceElem ? priceElem.innerText.replace(/[^0-9.]/g, '') : '';" +
        "    var shipElem = card.querySelector('.price-ship');" +
        "    var ship = shipElem ? shipElem.innerText : '';" +
        "    var link = titleElem.href || '';" +
        "    var container = card.querySelector('.item-container');" +
        "    var itemId = container ? container.id : '';" +
        "    results.push('\"' + itemId + '\",\"' + title + '\",\"' + price + '\",\"' + ship + '\",\"' + link + '\"');" +
        "}" +
        "return results;";

    static {
        System.setProperty("webdriver.chrome.silentOutput", "true");
        Logger.getLogger("org.openqa.selenium").setLevel(Level.OFF);
    }

    public static void main(String[] args) {
        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss");
        String timestamp = LocalDateTime.now().format(dtf);
        String csvFileName = "Newegg_Laptops_" + timestamp + ".csv";

        WebDriverManager.chromedriver().setup();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> terminateAllDrivers()));

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);

        try {
            csvWriter = new PrintWriter(new FileWriter(csvFileName, false));
            csvWriter.println("Item ID,Title,Price,Shipping,Product Link");
            csvWriter.flush();

            System.out.println("Output file: " + csvFileName);
            System.out.println("Discovering total catalog pages with PageSize=" + PAGE_SIZE + "...");
            
            int totalPages = getTotalPageCount();
            System.out.println("Discovered " + totalPages + " total pages (at " + PAGE_SIZE + " deals/page).");

            if (totalPages == 0) return;

            long startTime = System.currentTimeMillis();
            System.out.println("Launching Selenium crawl (" + THREAD_COUNT + " parallel threads)...");

            for (int page = 1; page <= totalPages; page++) {
                final int pageNumber = page;
                executor.submit(() -> crawlPageWithRetry(pageNumber, totalPages, 3));
            }

            executor.shutdown();
            boolean finished = executor.awaitTermination(15, TimeUnit.MINUTES);

            if (finished) {
                double durationSec = (System.currentTimeMillis() - startTime) / 1000.0;
                System.out.printf("Crawl finished in %.2f seconds! Output saved to %s%n", durationSec, csvFileName);
            } else {
                executor.shutdownNow();
            }

        } catch (IOException e) {
            System.err.println("File write error: " + e.getMessage());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            if (!executor.isTerminated()) executor.shutdownNow();
            terminateAllDrivers();
            if (csvWriter != null) csvWriter.close();
        }
    }

    private static String buildPageUrl(int pageNumber) {
        return CATEGORY_URL + "/Page-" + pageNumber + "?PageSize=" + PAGE_SIZE;
    }

    private static int getTotalPageCount() {
        WebDriver driver = createMaxSpeedDriver();
        int totalPages = 1;

        try {
            driver.get(buildPageUrl(1));
            waitForDomElement(driver, ".item-cells-wrap", 8000);

            // Extract total page count from pagination header (e.g., "1/8")
            String text = (String) ((JavascriptExecutor) driver).executeScript(
                "var el = document.querySelector('.list-tool-pagination-text'); return el ? el.innerText : '';"
            );
            
            if (!text.isEmpty()) {
                Matcher matcher = Pattern.compile("/\\s*(\\d+)").matcher(text);
                if (matcher.find()) {
                    totalPages = Integer.parseInt(matcher.group(1));
                }
            }
        } catch (Exception e) {
            System.err.println("Page discovery warning: " + e.getMessage());
        } finally {
            try { driver.quit(); } catch (Exception ignored) {}
            activeDrivers.remove(driver);
        }

        return totalPages;
    }

    private static void crawlPageWithRetry(int pageNumber, int totalPages, int maxRetries) {
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            boolean success = crawlPageTask(pageNumber, totalPages);
            if (success) return;
            
            try {
                Thread.sleep(500);
            } catch (InterruptedException ignored) {}
        }
        System.err.println("Failed to extract items from Page " + pageNumber + " after " + maxRetries + " attempts.");
    }

    private static boolean crawlPageTask(int pageNumber, int totalPages) {
        WebDriver driver = threadDriver.get();
        String targetUrl = buildPageUrl(pageNumber);

        try {
            driver.get(targetUrl);

            waitForDomElement(driver, ".item-cells-wrap .item-cell", 8000);

            JavascriptExecutor js = (JavascriptExecutor) driver;
            @SuppressWarnings("unchecked")
            List<String> rows = (List<String>) js.executeScript(FAST_EXTRACT_JS);

            if (rows != null && !rows.isEmpty()) {
                StringBuilder buffer = new StringBuilder();
                for (String row : rows) {
                    buffer.append(row).append("\n");
                }

                synchronized (csvWriter) {
                    csvWriter.print(buffer.toString());
                    csvWriter.flush();
                }

                int currentProgress = completedPages.incrementAndGet();
                System.out.printf("[%d/%d] Page %d finished (%d items extracted)%n", 
                        currentProgress, totalPages, pageNumber, rows.size());
                return true;
            }

        } catch (Exception ignored) {}
        return false;
    }

    private static void waitForDomElement(WebDriver driver, String cssSelector, long timeoutMs) {
        new FluentWait<>(driver)
                .withTimeout(Duration.ofMillis(timeoutMs))
                .pollingEvery(Duration.ofMillis(100))
                .ignoring(Exception.class)
                .until(d -> d.findElements(By.cssSelector(cssSelector)).size() > 0);
    }

    private static WebDriver createMaxSpeedDriver() {
        ChromeOptions options = new ChromeOptions();
        
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-extensions");
        options.addArguments("--disable-component-extensions-with-background-pages");
        options.addArguments("--disable-background-networking");
        options.addArguments("--disable-default-apps");
        options.addArguments("--disable-sync");
        options.addArguments("--metrics-recording-only");
        options.addArguments("--no-first-run");
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/122.0.0.0 Safari/537.36");
        
        options.setPageLoadStrategy(PageLoadStrategy.NONE);

        Map<String, Object> prefs = new HashMap<>();
        prefs.put("profile.managed_default_content_settings.images", 2);
        prefs.put("profile.managed_default_content_settings.stylesheet", 2);
        prefs.put("profile.managed_default_content_settings.fonts", 2);
        prefs.put("profile.managed_default_content_settings.sound", 2);
        options.setExperimentalOption("prefs", prefs);

        WebDriver driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofMillis(200));
        
        activeDrivers.add(driver);
        return driver;
    }

    private static void terminateAllDrivers() {
        for (WebDriver driver : activeDrivers) {
            try {
                if (driver != null) driver.quit();
            } catch (Exception ignored) {}
        }
        activeDrivers.clear();
    }
}