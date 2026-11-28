package org.cookieclicker.config;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.service.DriverFinder;

import java.io.File;
import java.net.InetAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Collections;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DriverFactory {

    private static final Pattern BROWSER_MAJOR_VERSION = Pattern.compile("\"Browser\"\\s*:\\s*\"[^\"]*/(\\d+)\\.");

    public static WebDriver createDriver() throws Exception {
        // 1. Tryb Docker z podpięciem do istniejącego Chromium przez CDP
        String debuggerAddress = System.getenv("SELENIUM_DEBUGGER_ADDRESS");
        if (debuggerAddress != null && !debuggerAddress.isBlank()) {
            return createDebuggerDriver(debuggerAddress.trim());
        }

        // Opcje startowe dla nowych instancji przeglądarki
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-blink-features=AutomationControlled");
        options.addArguments("--start-maximized");
        options.addArguments("--lang=pl-PL");
        options.setExperimentalOption("excludeSwitches", Collections.singletonList("enable-automation"));
        options.setExperimentalOption("useAutomationExtension", false);

        // 2. Tryb Docker z Selenium Grid (RemoteWebDriver)
        String remoteUrl = System.getenv("SELENIUM_REMOTE_URL");
        if (remoteUrl != null && !remoteUrl.isBlank()) {
            options.addArguments("--user-data-dir=/home/seluser/chrome-profile");
            return new RemoteWebDriver(URI.create(remoteUrl).toURL(), options);
        }

        // 3. Tryb lokalny (Windows)
        options.addArguments("--user-data-dir=C:\\chrome-cookie-profile");
        ChromeDriverService service = new ChromeDriverService.Builder()
                .usingDriverExecutable(new File("chromedriver.exe"))
                .withLogFile(new File("chromedriver.log"))
                .withVerbose(true)
                .build();

        return new ChromeDriver(service, options);
    }

    private static WebDriver createDebuggerDriver(String rawAddress) throws Exception {
        String resolvedAddress = resolveHostToIp(rawAddress);
        String majorVersion = waitForCdpAndReadMajorVersion(resolvedAddress, Duration.ofSeconds(30));

        ChromeOptions debugOptions = new ChromeOptions();
        debugOptions.setExperimentalOption("debuggerAddress", resolvedAddress);

        File driverExecutable = resolveChromeDriverExecutable(majorVersion);
        ChromeDriverService service = new ChromeDriverService.Builder()
                .usingDriverExecutable(driverExecutable)
                .build();
        return new ChromeDriver(service, debugOptions);
    }

    private static String resolveHostToIp(String address) throws Exception {
        int colonIdx = address.lastIndexOf(':');
        if (colonIdx <= 0) {
            return address;
        }
        String host = address.substring(0, colonIdx);
        String port = address.substring(colonIdx + 1);
        if ("localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)) {
            return address;
        }
        String ip = InetAddress.getByName(host).getHostAddress();
        return ip + ":" + port;
    }

    private static String waitForCdpAndReadMajorVersion(String address, Duration timeout) throws Exception {
        URI versionUri = URI.create("http://" + address + "/json/version");
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(2))
                .build();
        HttpRequest request = HttpRequest.newBuilder(versionUri)
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();

        long deadline = System.currentTimeMillis() + timeout.toMillis();
        Exception lastError = null;
        while (System.currentTimeMillis() < deadline) {
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    Matcher matcher = BROWSER_MAJOR_VERSION.matcher(response.body());
                    if (matcher.find()) {
                        return matcher.group(1);
                    }
                    return null;
                }
                lastError = new IllegalStateException("CDP /json/version returned HTTP " + response.statusCode());
            } catch (Exception e) {
                lastError = e;
            }
            Thread.sleep(1000);
        }
        throw new IllegalStateException("Nie udało się połączyć z Chromium CDP pod adresem " + address, lastError);
    }

    private static File resolveChromeDriverExecutable(String majorVersion) {
        String customPath = System.getenv("SELENIUM_CHROMEDRIVER_PATH");
        if (customPath != null && !customPath.isBlank()) {
            File customDriver = new File(customPath);
            if (customDriver.exists()) {
                return customDriver;
            }
        }

        ChromeOptions lookupOptions = new ChromeOptions();
        if (majorVersion != null && !majorVersion.isBlank()) {
            lookupOptions.setBrowserVersion(majorVersion);
        }
        ChromeDriverService defaultService = ChromeDriverService.createDefaultService();
        try {
            DriverFinder finder = new DriverFinder(defaultService, lookupOptions);
            return new File(finder.getDriverPath());
        } finally {
            defaultService.close();
        }
    }
}
