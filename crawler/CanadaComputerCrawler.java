package com.comp8547.assignment1;

import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class App {

    // Website URLs

    private static final String WINDOWS_LAPTOPS_URL =
        "https://www.canadacomputers.com/en/98/windows-laptops";

    private static final String GAMING_LAPTOPS_URL =
        "https://www.canadacomputers.com/en/103/gaming-laptops";

    private static final String BUSINESS_LAPTOPS_URL =
        "https://www.canadacomputers.com/en/93/business-laptops";
        

    // Selenium selectors
    // Selector for product cards
    private static final By PRODUCT_SELECTOR =
        By.cssSelector(
            "div.products.product-list div.js-product.product"
        );

    // Selector for the LOAD MORE ITEMS link
    private static final By LOAD_MORE_SELECTOR =
        By.xpath(
            "//a[contains(normalize-space(), 'LOAD MORE ITEMS')]"
        );

    // Selector for Add to cart buttons
    private static final By ADD_TO_CART_SELECTOR =
        By.cssSelector(
            "button.listing-addtocart"
        );

    // Selector for the search text box
    private static final By SEARCH_BOX_SELECTOR =
        By.name("s");

    // Main method

    public static void main(String[] args) {

        // Start Chrome browser using Selenium
        WebDriver driver = new ChromeDriver();

        // Store products collected from all categories
        List<String[]> allProducts = new ArrayList<>();

        try {

            // Task 1: interaction with different webpage elements.
            scrapeCategory(
                driver,
                WINDOWS_LAPTOPS_URL,
                "Windows Laptops",
                allProducts,
                true
            );

            // Task 2(a): Crawl a second category page.
            scrapeCategory(
                driver,
                GAMING_LAPTOPS_URL,
                "Gaming Laptops",
                allProducts,
                false
            );

            // Task 2(b): Crawl a third category page.
            scrapeCategory(
                driver,
                BUSINESS_LAPTOPS_URL,
                "Business Laptops",
                allProducts,
                false
            );

            // Display total number of collected records
            System.out.println();
            System.out.println(
                "=========================================="
            );

            System.out.println(
                "Total products collected before duplicates: "
                + allProducts.size()
            );

            System.out.println(
                "=========================================="
            );
            
            // Remove duplicate products.
            List<String[]> uniqueProducts =
                removeDuplicates(allProducts);

            System.out.println(
                "Unique products after removing duplicates: "
                + uniqueProducts.size()
            );

            // Save all results into one CSV file
            saveToCsv(uniqueProducts);

        } finally {

            // Close the Chrome browser
            driver.quit();
        }
    }

    // Scrape one category
    private static void scrapeCategory(
            WebDriver driver,
            String url,
            String categoryName,
            List<String[]> allProducts,
            boolean demonstrateInteractions) {

        System.out.println();
        System.out.println(
            "=========================================="
        );

        System.out.println(
            "Starting category: " + categoryName
        );

        System.out.println(
            "=========================================="
        );

        // Open the category page
        driver.get(url);

        WebDriverWait wait =
            new WebDriverWait(
                driver,
                Duration.ofSeconds(10)
            );

        // Wait until the first products appear
        wait.until(
            ExpectedConditions.visibilityOfElementLocated(
                PRODUCT_SELECTOR
            )
        );

        System.out.println(
            "Initial products loaded: "
            + driver.findElements(PRODUCT_SELECTOR).size()
        );
        
        // Task 1.2: interaction with a text box and a button.
        if (demonstrateInteractions) {

            // Demonstrate search text box interaction
            interactWithSearchBox(driver, wait);

            driver.get(WINDOWS_LAPTOPS_URL);

            wait.until(
                ExpectedConditions.visibilityOfElementLocated(
                    PRODUCT_SELECTOR
                )
            );

            // Demonstrate Add to cart button interaction
            interactWithAddToCart(driver, wait);
        }

        // TASK 3: Repeatedly click LOAD MORE ITEMS and wait for dynamically loaded products.
        loadAllProducts(driver, wait);

        // Find all products after dynamic loading is complete
        List<WebElement> products =
            driver.findElements(PRODUCT_SELECTOR);


        System.out.println(
            "Final products loaded for "
            + categoryName
            + ": "
            + products.size()
        );

        int successfulProducts = 0;

        // Extract product information from each product card.
        for (WebElement product : products) {

            try {

                // Find product name and URL
                WebElement productLink =
                    product.findElement(
                        By.cssSelector(
                            "h2.product-title a"
                        )
                    );

                String productName =
                    productLink.getText().trim();


                String productUrl =
                    productLink.getAttribute("href");


                // Find product price
                WebElement productDescription =
                    product.findElement(
                        By.cssSelector(
                            "div.product-description"
                        )
                    );

                String price =
                    productDescription.getAttribute(
                        "data-final_price"
                    );

                // Store the category, product name, price and URL as one record.
                allProducts.add(
                    new String[] {
                        categoryName,
                        productName,
                        price,
                        productUrl
                    }
                );

                successfulProducts++;

            } catch (Exception e) {

                // If one product cannot be extracted, continue with the remaining products.
                System.out.println(
                    "Could not extract one product from "
                    + categoryName
                );
            }
        }

        System.out.println(
            "Successfully extracted: "
            + successfulProducts
        );
    }

    // Task 1.2(a) - Search text box interaction

    /*
     * interaction with a text box.
     *
     * Selenium finds the search box, enters "tablet",
     * and submits the search using the Enter key.
     */
    private static void interactWithSearchBox(
            WebDriver driver,
            WebDriverWait wait) {

        System.out.println();
        System.out.println(
            "Finding search text box..."
        );

        try {

            // Wait until the search box can be interacted with
            WebElement searchBox =
                wait.until(
                    ExpectedConditions.elementToBeClickable(
                        SEARCH_BOX_SELECTOR
                    )
                );

            System.out.println(
                "Search text box found."
            );

            // Enter the search term
            searchBox.sendKeys("tablet");

            System.out.println(
                "Entered search term: tablet"
            );

            // Submit the search using the Enter key
            searchBox.sendKeys(Keys.ENTER);

            System.out.println(
                "Search submitted."
            );

            /*
             * Wait until the search page is loaded.
             */
            wait.until(
                ExpectedConditions.urlContains("/search")
            );

            System.out.println(
                "Tablet search results loaded."
            );

        } catch (Exception e) {

            System.out.println(
                "Could not interact with search box: "
                + e.getMessage()
            );
        }
    }

    // Task 1.2(b) - Add to cart interaction

    /*
     * Demonstrates interaction with a button.
     *
     * Selenium finds the Add to cart button and
     * clicks it.
     */
    private static void interactWithAddToCart(
            WebDriver driver,
            WebDriverWait wait) {

        System.out.println();
        System.out.println(
            "Finding Add to cart button..."
        );

        try {

            // Wait until the button becomes clickable
            WebElement addToCartButton =
                wait.until(
                    ExpectedConditions.elementToBeClickable(
                        ADD_TO_CART_SELECTOR
                    )
                );

            System.out.println(
                "Add to cart button found."
            );

            // Click the Add to cart button
            addToCartButton.click();

            System.out.println(
                "Add to cart button clicked successfully."
            );

        } catch (Exception e) {

            System.out.println(
                "Could not interact with Add to cart button: "
                + e.getMessage()
            );
        }
    }

    // Task 3 - Dynamic "Load More" functionality

    /*
     * Repeatedly clicks LOAD MORE ITEMS until no more
     * products are available.
     *
     * WebDriverWait is used to wait for the new
     * products to appear after each click.
     */
    private static void loadAllProducts(
            WebDriver driver,
            WebDriverWait wait) {

        while (true) {

            // Count the products currently displayed
            List<WebElement> products =
                driver.findElements(PRODUCT_SELECTOR);

            final int productsBeforeClick =
                products.size();

            System.out.println(
                "Currently loaded products: "
                + productsBeforeClick
            );

            // Find the LOAD MORE ITEMS link
            List<WebElement> loadMoreButtons =
                driver.findElements(
                    LOAD_MORE_SELECTOR
                );

            /*
             * If the button does not exist,
             * all available products have been loaded.
             */
            if (loadMoreButtons.isEmpty()) {

                System.out.println(
                    "No LOAD MORE ITEMS button found."
                );

                break;
            }

            WebElement loadMoreButton =
                loadMoreButtons.get(0);

            if (!loadMoreButton.isDisplayed()
                    || !loadMoreButton.isEnabled()) {

                System.out.println(
                    "LOAD MORE ITEMS button is unavailable."
                );

                break;
            }

            System.out.println(
                "Clicking LOAD MORE ITEMS..."
            );

            // Click the Load More link
            loadMoreButton.click();

            // Wait until the number of products increases after the click.
            try {

                wait.until(driverInstance -> {

                    List<WebElement> updatedProducts =
                        driverInstance.findElements(
                            PRODUCT_SELECTOR
                        );

                    return updatedProducts.size()
                        > productsBeforeClick;
                });

            } catch (Exception e) {

                System.out.println(
                    "No additional products were loaded."
                );

                break;
            }
        }
    }

    // Remove duplicate products
    // Removes duplicate products using their product URL as the unique identifier.    
    private static List<String[]> removeDuplicates(
            List<String[]> products) {

        List<String[]> uniqueProducts =
            new ArrayList<>();

        Set<String> productUrls =
            new HashSet<>();

        for (String[] product : products) {

            String productUrl =
                product[3];

            // HashSet.add() returns false if the URL has already been added.
            if (productUrls.add(productUrl)) {

                uniqueProducts.add(product);
            }
        }

        return uniqueProducts;
    }

    // Save combined results to CSV
    /*
     * Saves all products collected from the three
     * category pages into one CSV file.
     */
    private static void saveToCsv(
            List<String[]> products) {

        // Create output directory if it does not exist
        File outputDirectory =
            new File("output");

        if (!outputDirectory.exists()) {

            outputDirectory.mkdirs();
        }

        // Create the CSV file
        File csvFile =
            new File(
                outputDirectory,
                "canada_computers_laptops.csv"
            );

        try (
            BufferedWriter writer =
                new BufferedWriter(
                    new FileWriter(csvFile)
                )
        ) {

            // Write CSV header
            writer.write(
                "Category,Product Name,Price,Product URL"
            );

            writer.newLine();

            // Write every product record.
            for (String[] product : products) {

                String category =
                    product[0];

                String name =
                    product[1];

                String price =
                    product[2];

                String url =
                    product[3];

                // Escape quotation marks so that product names are valid CSV values.
                category =
                    category.replace(
                        "\"",
                        "\"\""
                    );

                name =
                    name.replace(
                        "\"",
                        "\"\""
                    );

                price =
                    price.replace(
                        "\"",
                        "\"\""
                    );

                url =
                    url.replace(
                        "\"",
                        "\"\""
                    );

                // Write one product per CSV row
                writer.write(
                    "\"" + category + "\","
                    + "\"" + name + "\","
                    + "\"" + price + "\","
                    + "\"" + url + "\""
                );

                writer.newLine();
            }

            System.out.println();
            System.out.println(
                "=========================================="
            );

            System.out.println(
                "CSV created successfully!"
            );

            System.out.println(
                "Total unique products saved: "
                + products.size()
            );

            System.out.println(
                "File: "
                + csvFile.getAbsolutePath()
            );

            System.out.println(
                "=========================================="
            );

        } catch (IOException e) {

            System.out.println(
                "Error writing CSV: "
                + e.getMessage()
            );
        }
    }
}