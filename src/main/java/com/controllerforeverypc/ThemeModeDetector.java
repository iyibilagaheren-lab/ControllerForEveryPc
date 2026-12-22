package com.controllerforeverypc;

import java.io.IOException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ThemeModeDetector {
    public static boolean systemUsesLightTheme() {
        if (!System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("windows")) {
            return false;
        }
        Process process = null;
        try {
            process = new ProcessBuilder("reg", "query",
                    "HKCU\\Software\\Microsoft\\Windows\\CurrentVersion\\Themes\\Personalize",
                    "/v", "AppsUseLightTheme").redirectErrorStream(true).start();
            if (!process.waitFor(2, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return false;
            }
            String result = new String(process.getInputStream().readAllBytes());
            Matcher value = Pattern.compile("AppsUseLightTheme\\s+REG_DWORD\\s+0x([0-9a-f]+)",
                    Pattern.CASE_INSENSITIVE).matcher(result);
            return value.find() && Integer.parseInt(value.group(1), 16) != 0;
        } catch (IOException exception) {
            System.err.println("Windows tema tercihi okunamadı: " + exception.getMessage());
            return false;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
