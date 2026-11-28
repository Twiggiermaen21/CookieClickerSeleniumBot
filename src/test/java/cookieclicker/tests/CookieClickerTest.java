package cookieclicker.tests;

import cookieclicker.base.BaseTest;
import cookieclicker.pages.GamePage;
import cookieclicker.pages.StatsPage;
import io.qameta.allure.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

@Epic("Cookie Clicker Automation")
@Feature("Gameplay & Store Progression")
class CookieClickerTest extends BaseTest {

    @Test
    @Story("Automated cookie farming and upgrading")
    @Severity(SeverityLevel.NORMAL)
    @DisplayName("Play Cookie Clicker for 1 hour and purchase upgrades")
    @Description("Opens Cookie Clicker in Polish, checks initial stats, and runs a 1-hour loop clicking the big cookie and buying upgrades/products every 10 seconds.")
    public void playCookieClicker() throws InterruptedException {
        GamePage game = new GamePage(driver);
        StatsPage stats = new StatsPage(driver);

        game.open();
        game.startGameInPolish();

        Thread.sleep(5000);
        game.overlays().dismissAllBannersIfPresent();
        stats.reportStats("START");

        long sessionMinutes = resolveSessionDurationMinutes();
        try {
            runAutomatedGameplayLoop(game, Duration.ofMinutes(sessionMinutes));
        } finally {
            try {
                stats.reportStats("KONIEC");
            } catch (Exception e) {
                System.err.println("Nie udało się zapisać statystyk końcowych: " + e.getMessage());
            }
        }
    }

    private long resolveSessionDurationMinutes() {
        String envMinutes = System.getenv("SESSION_DURATION_MINUTES");
        if (envMinutes != null && !envMinutes.isBlank()) {
            try {
                long parsed = Long.parseLong(envMinutes.trim());
                if (parsed > 0) return parsed;
            } catch (NumberFormatException ignored) {
            }
        }
        return 10;
    }

    @Step("Run automated gameplay loop for {duration}")
    private void runAutomatedGameplayLoop(GamePage game, Duration duration) {
        long lastStoreCheckTime = System.currentTimeMillis();
        long lastGoldenCheckTime = 0;
        long endTime = System.currentTimeMillis() + duration.toMillis();

        while (System.currentTimeMillis() < endTime) {
            game.cookieArea().clickBigCookieBurst(15);

            long now = System.currentTimeMillis();
            if (now - lastGoldenCheckTime >= 2_000) {
                game.cookieArea().clickGoldenCookieIfPresent();
                lastGoldenCheckTime = now;
            }
            if (now - lastStoreCheckTime >= 60_000) {
                performPeriodicStoreAndPopupCheck(game);
                lastStoreCheckTime = now;
            }
        }
    }

    private void performPeriodicStoreAndPopupCheck(GamePage game) {
        game.overlays().closeNotificationsAndPopups();
        game.store().buyAllAvailableUpgrades();
        game.store().buyBestAvailableProducts();
        game.cookieArea().cookieData();
    }

}