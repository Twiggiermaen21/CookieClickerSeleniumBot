package cookieclicker.components.store;

import cookieclicker.components.BaseComponent;
import io.qameta.allure.Allure;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class ProductsComponent extends BaseComponent {

    private static final By ENABLED_PRODUCTS = By.cssSelector("#products > div.product.unlocked.enabled");
    private final GameJsClient gameJs;

    public ProductsComponent(WebDriver driver, GameJsClient gameJs) {
        super(driver);
        this.gameJs = gameJs;
    }

    public void buyBestAvailable() {
        int maxPurchases = 50;
        for (int attempt = 0; attempt < maxPurchases; attempt++) {
            List<WebElement> enabledProducts = driver.findElements(ENABLED_PRODUCTS);
            if (enabledProducts.isEmpty()) break;

            Optional<WebElement> bestProduct = enabledProducts.stream()
                    .filter(p -> getProductIndex(p) >= 0)
                    .min(Comparator.comparingDouble(p -> gameJs.getProductPaybackTime(getProductIndex(p))));
            if (bestProduct.isEmpty()) break;

            try {
                WebElement product = bestProduct.get();
                int index = getProductIndex(product);
                String productName = gameJs.getProductName(index);

                actions.moveToElement(product).perform();
                product.click();

                String owned = getProductOwned(index);
                logPurchase("Kupiono produkt: " + productName + " (lvl: " + owned + ")");
            } catch (StaleElementReferenceException ignored) {
            } catch (ElementClickInterceptedException e) {
                break;
            }
        }
    }

    private int getProductIndex(WebElement product) {
        String id = product.getAttribute("id");
        if (id == null || !id.startsWith("product")) return -1;
        return Integer.parseInt(id.replace("product", ""));
    }

    private String getProductOwned(int index) {
        if (index < 0) return "?";
        List<WebElement> ownedEl = driver.findElements(By.id("productOwned" + index));
        if (ownedEl.isEmpty() || ownedEl.getFirst().getText().isBlank()) return "0";
        return ownedEl.getFirst().getText().trim();
    }

    private void logPurchase(String message) {
        System.out.println(message);
        Allure.step(message);
    }
}