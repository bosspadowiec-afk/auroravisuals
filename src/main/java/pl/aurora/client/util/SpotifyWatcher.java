package pl.aurora.client.util;

import pl.aurora.client.module.ModuleManager;
import pl.aurora.client.modules.HudModules;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * Odczytuje aktualnie grany utwór Spotify (bez logowania):
 *  - Windows: tytuł okna Spotify (jeden lekki proces PowerShell w tle, sam się zamyka z grą)
 *  - Linux: playerctl,  - macOS: osascript
 */
public final class SpotifyWatcher {
    private SpotifyWatcher() {}

    private static volatile String track;
    private static volatile Process winProc;

    public static String track() { return track; }

    public static void start() {
        Thread t = new Thread(SpotifyWatcher::loop, "Aurora-Spotify");
        t.setDaemon(true);
        t.start();
        Runtime.getRuntime().addShutdownHook(new Thread(SpotifyWatcher::stopWin));
    }

    private static boolean wanted() {
        HudModules.Spotify s = ModuleManager.get(HudModules.Spotify.class);
        return s != null && s.isEnabled();
    }

    private static void loop() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        while (true) {
            try {
                if (!wanted()) {
                    stopWin();
                    track = null;
                    Thread.sleep(1500);
                    continue;
                }
                if (os.contains("win")) windows();
                else if (os.contains("mac")) { track = clean(run("osascript", "-e",
                        "if application \"Spotify\" is running then tell application \"Spotify\" to if player state is playing then return (artist of current track) & \" - \" & (name of current track)")); Thread.sleep(2000); }
                else {
                    String status = run("playerctl", "-p", "spotify", "status");
                    track = status != null && status.trim().equals("Playing")
                            ? clean(run("playerctl", "-p", "spotify", "metadata", "--format", "{{artist}} - {{title}}")) : null;
                    Thread.sleep(2000);
                }
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) {
                track = null;
                try { Thread.sleep(5000); } catch (InterruptedException e) { return; }
            }
        }
    }

    private static void windows() throws Exception {
        long pid = ProcessHandle.current().pid();
        String script = String.join("\n",
                "[Console]::OutputEncoding=[System.Text.Encoding]::UTF8",
                "while($true){",
                "  if(-not (Get-Process -Id " + pid + " -ErrorAction SilentlyContinue)){ exit }",
                "  $p = Get-Process -Name Spotify -ErrorAction SilentlyContinue | Where-Object { $_.MainWindowTitle -ne '' } | Select-Object -First 1",
                "  if($p){ [Console]::Out.WriteLine($p.MainWindowTitle) } else { [Console]::Out.WriteLine('<none>') }",
                "  [Console]::Out.Flush()",
                "  Start-Sleep -Milliseconds 1500",
                "}");
        String enc = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
        Process p = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-EncodedCommand", enc)
                .redirectErrorStream(true).start();
        winProc = p;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (!wanted()) break;
                line = line.replace("﻿", "").trim();
                // tytuł "Spotify" / "Spotify Premium" / "Spotify Free" = pauza
                if (line.equals("<none>") || line.isEmpty() || line.startsWith("Spotify") || !line.contains(" - ")) track = null;
                else track = line;
            }
        } finally {
            stopWin();
        }
        Thread.sleep(3000);
    }

    private static void stopWin() {
        Process p = winProc;
        if (p != null) { p.destroy(); winProc = null; }
    }

    private static String run(String... cmd) {
        try {
            Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
            String out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            if (!p.waitFor(3, TimeUnit.SECONDS)) p.destroyForcibly();
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static String clean(String s) {
        if (s == null) return null;
        s = s.trim();
        return s.isEmpty() || s.equals("-") || s.startsWith("No players") ? null : s;
    }
}
