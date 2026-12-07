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

public class HomeGadgetsCrawler {

    private static final String BASE_URL = "https://www.homegadgets.ca/laptops?per=45";
    private static final int MAX_PAGES_TO_CHECK = 35; // Adjust based on expected total pages
    private static final int THREAD_POOL_SIZE = 6;    // Optimized for 6-core CPUs

    private static final Set<String> processedUrls = ConcurrentHashMap.newKeySet();
    private static final AtomicInteger totalScraped = new AtomicInteger(0);

    public static void main(String[] args) {
        long startTime = System.currentTimeMillis();
        System.out.println("=== Initializing High-Speed Multi-Threaded Crawler ===");

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy_MM_dd_HH_mm_ss"));
        String csvFileName = "HomeGadgets_All_Laptops_" + timestamp + ".csv";

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_POOL_SIZE);

        try (PrintWriter writer = new PrintWriter(new FileWriter(csvFileName, false))) {
            // Write CSV Header
            writer.println("Title,Price,PageNumber,URL");
            writer.flush();

            List<Future<List<LaptopItem>>> futures = new ArrayList<>();

            // Submit page scraping tasks to the thread pool
            for (int page = 1; page <= MAX_PAGES_TO_CHECK; page++) {
                final int pageNum = page;
                futures.add(executor.submit(() -> scrapePage(pageNum)));
            }

            // Collect results as tasks complete
            for (Future<List<LaptopItem>> future : futures) {
                try {
                    List<LaptopItem> pageItems = future.get();
                    synchronized (writer) {
                        for (LaptopItem item : pageItems) {
                            writer.printf("\"%s\",\"%s\",\"%d\",\"%s\"\n", item.title, item.price, item.page, item.url);
                            totalScraped.incrementAndGet();
                        }
                        writer.flush();
                    }
                } catch (Exception e) {
                    System.err.println("Task execution exception: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.err.println("CSV File Error: " + e.getMessage());
        } finally {
            executor.shutdown();
            try {
                if (!executor.awaitTermination(60, TimeUnit.SECONDS)) {
                    executor.shutdownNow();
                }
            } catch (InterruptedException e) {
                executor.shutdownNow();
            }
        }

        long elapsedTime = (System.currentTimeMillis() - startTime) / 1000;
        System.out.println("\n=== Complete! Exported " + totalScraped.get() + " rows in " + elapsedTime + " seconds ===");
    }

    private static List<LaptopItem> scrapePage(int pageNum) {
        List<LaptopItem> items = new ArrayList<>();
        String targetPageUrl = BASE_URL + "&page=" + pageNum;

        // Configure headless Chrome for fast execution
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless=new");
        options.addArguments("--disable-gpu");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--window-size=1280,720");
        options.addArguments("--blink-settings=imagesEnabled=false"); // Disable images for speed
        options.setPageLoadStrategy(PageLoadStrategy.EAGER);         // Fast DOM interactive strategy
        options.addArguments("user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");

        WebDriver driver = null;
        try {
            driver = new ChromeDriver(options);
            driver.get(targetPageUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(4));
            try {
                wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("a")));
            } catch (Exception ignored) {}

            List<WebElement> productLinks = driver.findElements(By.cssSelector("a[href*='/laptops/'], a[href*='/laptop/']"));

            for (WebElement link : productLinks) {
                try {
                    String href = link.getAttribute("href");

                    if (href == null || href.isEmpty() || !href.contains("/laptops") || href.equals(BASE_URL)) {
                        continue;
                    }

                    if (!processedUrls.add(href)) {
                        continue; // Skip if already scraped by another thread
                    }

                    String title = link.getText().trim();
                    if (title.isEmpty()) {
                        title = link.getAttribute("title");
                    }

                    if (title == null || title.trim().isEmpty() || title.equalsIgnoreCase("Laptops")) {
                        continue;
                    }

                    title = title.replace("\n", " ").replace("\r", " ").replace("\"", "'").trim();

                    String price = "N/A";
                    try {
                        WebElement parent = link.findElement(By.xpath("./ancestor::div[position()<=2]"));
                        String parentText = parent.getText();

                        for (String line : parentText.split("\n")) {
                            if (line.contains("$")) {
                                price = line.trim().replaceAll("[^0-9.$]", "");
                                break;
                            }
                        }
                    } catch (Exception ignored) {}

                    items.add(new LaptopItem(title, price, pageNum, href));

                } catch (Exception ignored) {}
            }

            System.out.println("Page " + pageNum + " completed. Scraped " + items.size() + " items.");

        } catch (Exception e) {
            System.err.println("Error scraping page " + pageNum + ": " + e.getMessage());
        } finally {
            if (driver != null) {
                driver.quit();
            }
        }

        return items;
    }

    private static class LaptopItem {
        String title;
        String price;
        int page;
        String url;

        LaptopItem(String title, String price, int page, String url) {
            this.title = title;
            this.price = price;
            this.page = page;
            this.url = url;
        }
    }
}