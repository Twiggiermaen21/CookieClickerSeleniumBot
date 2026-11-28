package cookieclicker.components;

import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CookieAreaComponent extends BaseComponent {

    private static final By BIG_COOKIE = By.id("bigCookie");
    private WebElement bigCookieBtn;
    private static final By GOLDEN_COOKIE = By.cssSelector("#shimmers .shimmer");

    private static final  Pattern cookiesPattern = Pattern.compile("([\\d.,]+(?:\\s+[a-zA-Z]+)?)\\s+ciastk");
    private static final  Pattern perSecondPattern = Pattern.compile("na sekundę:\\s*([\\d.,]+(?:\\s+[a-zA-Z]+)?)");


    public CookieAreaComponent(WebDriver driver) {
        super(driver);
    }

    public void waitUntilReady() {
        bigCookieBtn = wait.until(ExpectedConditions.elementToBeClickable(BIG_COOKIE));
    }

    public void cookieData() {
        List<WebElement> cookieElements = driver.findElements(By.id("cookies"));
        if (cookieElements.isEmpty()) return;

        String text = cookieElements.getFirst().getText();
        String cookies = extract(cookiesPattern, text);
        String perSecond = extract(perSecondPattern, text);

        System.out.println("Ciastka: " + cookies + " | Na sekundę: " + perSecond);
    }

    private static String extract(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).replaceAll("\\s+", " ").trim();
        }
        return null;
    }

    public void clickBigCookie() {
        clickBigCookieBurst(1);
    }

    public void clickBigCookieBurst(int count) {
        if (count <= 0) return;
        try {
            if (bigCookieBtn == null) {
                waitUntilReady();
            }
            performBurstClick(count);
        } catch (StaleElementReferenceException e) {
            waitUntilReady();
            performBurstClick(count);
        } catch (ElementClickInterceptedException ignored) {
            // Chwilowy overlay/popup zostanie zamknięty przy kolejnym sprawdzeniu okresowym
        }
    }

    private void performBurstClick(int count) {
        Actions burst = new Actions(driver).moveToElement(bigCookieBtn);
        for (int i = 0; i < count; i++) {
            burst.click();
        }
        burst.perform();
    }

    public void clickGoldenCookieIfPresent() {
        List<WebElement> shimmers = driver.findElements(GOLDEN_COOKIE);
        if (!shimmers.isEmpty()) {
            try {
                shimmers.getFirst().click();
            } catch (Exception ignored) {
                // Złote ciastko mogło zniknąć ułamek sekundy przed kliknięciem
            }
        }
    }
}