package newegg.caCrawler;

import org.openqa.selenium.By;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class PCCanadaCrawler {

    private static final String BASE_URL = "https://www.pc-canada.com/cat/computer-systems/notebooks";
    private static final int MAX_PAGES = 100;
    private static final int THREAD_POOL_SIZE = 3; // Safe concurrency to prevent WAF bot blocking
    
    private static final Pattern PRICE_PATTERN = Pattern.compile("\\$\\s*([0-9,]+\\.[0-9]{2})");
    private static final Set<String> processedUrls = Collections.synchronizedSet(new HashSet<>());
    private static final AtomicInteger totalScraped = new AtomicInteger(0);
    private static final Object writerLock = new Object();

    public static void main(String[] args) {
        System.out.println("=== Starting Fixed Multithreaded PC-Canada Crawler ===");
        System.out.println("Running " + THREAD_POOL_SIZE + " parallel worker threads...");

        System.setProperty("webdriver.chrome.silentOutput", "true");
        java.util.logging.Logger.getLogger("org.openqa.selenium").setLevel(java.util.logging.Level.OFF);

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));
        String csvFileName = "PCCanada_All_Laptops_Fast_" + timestamp + ".csv";

        long startTime = System.currentTimeMillis();

        try (PrintWriter writer = new PrintWriter(new FileWriter(csvFileName, false))) {
            writer.println("Item ID,Title,Price,Shipping,Product Link");
            writer.flush();

            ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);
            List<Future<?>> futures = new ArrayList<>();

            for (int page = 1; page <= MAX_PAGES; page++) {
                final int pageNum = page;
                futures.add(executor.submit(() -> processPage(pageNum, writer)));
            }

            executor.shutdown();
            boolean finished = executor.awaitTermination(45, TimeUnit.MINUTES);

            long durationSeconds = (System.currentTimeMillis() - startTime) / 1000;
            System.out.println("\n=== Complete! Exported " + totalScraped.get() + " items in " + durationSeconds + "s to " + csvFileName + " ===");

        } catch (IOException | InterruptedException e) {
            System.err.println("Execution Error: " + e.getMessage());
        }
    }

    private static void processPage(int pageNum, PrintWriter writer) {
        String targetUrl = (pageNum == 1) ? BASE_URL : BASE_URL + "?page=" + pageNum;
        WebDriver driver = null;
        int pageItemsCount = 0;

        try {
            // Small jittered delay to desynchronize thread startup requests
            Thread.sleep((pageNum % THREAD_POOL_SIZE) * 800L);

            driver = createFreshDriver();
            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));

            driver.get(targetUrl);

            try {
                wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("a[href*='/item/']")));
                Thread.sleep(2000); // Wait for dynamic AJAX items to hydrate
            } catch (Exception e) {
                // Timeout threshold passed
            }

            List<WebElement> cards = driver.findElements(
                By.xpath("//a[contains(@href, '/item/')]//ancestor::div[contains(@class,'product') or contains(@class,'item') or contains(@class,'card') or position()=1]")
            );

            if (cards.isEmpty()) {
                cards = driver.findElements(By.cssSelector("tr[id*='tr_item'], tr.product-row, div.product-card"));
            }

            for (WebElement card : cards) {
                try {
                    String productLink = "";
                    String title = "";
                    String itemId = "N/A";
                    String price = "N/A";

                    List<WebElement> linkElem = card.findElements(By.cssSelector("a[href*='/item/']"));
                    if (linkElem.isEmpty()) continue;
                    productLink = linkElem.get(0).getAttribute("href");

                    if (productLink == null || productLink.contains("/cart/") || productLink.contains("/care/") || !processedUrls.add(productLink)) {
                        continue;
                    }

                    for (WebElement l : linkElem) {
                        String attrTitle = l.getAttribute("title");
                        String textTitle = l.getText().trim();

                        if (attrTitle != null && attrTitle.length() > 15 && !attrTitle.toLowerCase().contains("shopper from")) {
                            title = attrTitle;
                            break;
                        } else if (textTitle.length() > 15 && !textTitle.toLowerCase().contains("shopper from")) {
                            title = textTitle;
                            break;
                        }
                    }

                    if (title.isEmpty()) {
                        String cardText = card.getText();
                        for (String line : cardText.split("\n")) {
                            String cleanLine = line.trim();
                            if (cleanLine.length() > 15 && !cleanLine.contains("$") && !cleanLine.toLowerCase().contains("shopper from")) {
                                title = cleanLine;
                                break;
                            }
                        }
                    }

                    if (title.isEmpty() || title.length() < 10) continue;
                    title = title.replace("\n", " ").replace("\r", " ").replace("\"", "'").trim();

                    // Item ID from URL slug
                    String[] parts = productLink.split("/item/");
                    if (parts.length > 1) {
                        String[] subParts = parts[1].split("/");
                        if (subParts.length >= 2) {
                            itemId = subParts[1].split("\\?")[0].replace(".html", "").toUpperCase().replace("-", "/");
                        } else if (subParts.length == 1) {
                            itemId = subParts[0].split("\\?")[0].replace(".html", "").toUpperCase().replace("-", "/");
                        }
                    }

                    // Price extraction
                    List<WebElement> priceElems = card.findElements(By.cssSelector(".price, .amount, .prod-price, [class*='price']"));
                    for (WebElement pe : priceElems) {
                        String pTxt = pe.getText().trim();
                        if (pTxt.contains("$")) {
                            Matcher m = PRICE_PATTERN.matcher(pTxt);
                            if (m.find()) {
                                price = m.group(1).replace(",", "");
                                break;
                            }
                        }
                    }

                    if (price.equals("N/A")) {
                        String cardText = card.getText();
                        Matcher m = PRICE_PATTERN.matcher(cardText);
                        while (m.find()) {
                            String matchedVal = m.group(1).replace(",", "");
                            double numVal = Double.parseDouble(matchedVal);
                            if (numVal > 50.0) {
                                price = String.format("%.2f", numVal);
                                break;
                            }
                        }
                    }

                    String shipping = "Free Shipping";

                    synchronized (writerLock) {
                        writer.printf("\"%s\",\"%s\",\"%s\",\"%s\",\"%s\"\n", itemId, title, price, shipping, productLink);
                        writer.flush();
                    }

                    totalScraped.incrementAndGet();
                    pageItemsCount++;

                } catch (Exception ignored) {}
            }

            System.out.println("[Thread " + Thread.currentThread().getId() + "] Page " + pageNum + " finished -> Scraped " + pageItemsCount + " items.");

        } catch (Exception e) {
            System.err.println("[Thread " + Thread.currentThread().getId() + "] Error on Page " + pageNum + ": " + e.getMessage());
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }
    }

    private static WebDriver createFreshDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("--log-level=3");
        options.addArguments("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
        
        // PageLoadStrategy NORMAL ensures DOM and JS event loop are fully initialized
        options.setPageLoadStrategy(PageLoadStrategy.NORMAL);

        // Block image loading only (Stylesheets remain enabled for layout calculation)
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("profile.managed_default_content_settings.images", 2);
        options.setExperimentalOption("prefs", prefs);

        return new ChromeDriver(options);
    }
}