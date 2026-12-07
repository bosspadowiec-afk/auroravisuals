# Aurora Client: Fabric 1.21.4 (działa z Sodium)

Wizualny mod-klient: 68 modułów, GUI pod **P**, przeciągany HUD, Target ESP, Spotify,
zorza polarna, animowane tła menu, efekty uderzeń (duszek) i zabójstw (Kosiarz), FPS Boost.

## Jak zbudować plik .jar
1. Zainstaluj **Javę 21** (np. Temurin / Adoptium).
2. Rozpakuj ten folder.
3. Otwórz terminal w folderze i wpisz:
   - Windows: `gradlew.bat build`
   - Linux / macOS: `./gradlew build`
4. Gotowy plik: `build/libs/aurora-client-1.0.0.jar`

Pierwsze budowanie trwa kilka minut, bo pobiera Minecrafta i Fabric.

## Instalacja
1. Zainstaluj **Fabric Loader** dla 1.21.4: https://fabricmc.net/use/installer/
2. Do folderu `.minecraft/mods` wrzuć:
   - `aurora-client-1.0.0.jar`
   - **Fabric API** dla 1.21.4
   - **Sodium** dla 1.21.4 (opcjonalnie, ale polecane)

## Sterowanie
| Klawisz | Akcja |
|---|---|
| **P** | otwiera GUI |
| **C** (przytrzymaj) | Zoom |
| LPM na module | włącz / wyłącz |
| PPM na module | ustawienia |
| ŚPM (kółko) na module | przypisz klawisz (ESC = usuń) |
| przeciąganie | przesuwanie paneli i elementów HUD |
| pisanie w GUI | wyszukiwarka modułów |
| przycisk **⚡ BOOST FPS** | jedno kliknięcie = więcej FPS |

Klawisze P i C zmienisz w: Opcje → Sterowanie → Aurora Client.
Ustawienia zapisują się w `config/auroraclient.json`.

## Lista modułów (68)
**HUD (21):** Watermark, ArrayList, Coords, FPS, Ping, CPS, Speed, ArmorHUD, PotionHUD, TargetHUD,
Spotify, Keystrokes, Clock, Compass, SessionInfo, InventoryHUD, ServerIP, TotemCounter, ComboCounter,
Durability, Memory

**Wizualne (19):** TargetESP (Okrąg / Orby / Duszki / Pudełko), Fullbright, Crosshair, NoHurtCam,
ViewModel, Trails, JumpCircles, ChinaHat, BlockOverlay, Zoom, HitNumbers, Vignette, LowHPWarning,
SlowSwing, Hitboxes, NoFovChange, NoDistortion, NoBobbing, MenuBackground (Zorza / Galaktyka / Zachód /
Ocean / Neon)

**Świat (5):** Aurora (zorza polarna), ShootingStars, TimeChanger, WeatherChanger, WorldParticles

**Efekty (6):** HitEffects (Duszek, Serca, Iskry, Dusze, Totem, Gwiazdki), HitSound, CritParticles,
KillEffects (Kosiarz, Piorun, Krew, Duszek, Fajerwerki, Totem, Fala), KillSound, KillNotify

**Optymalizacja (13):** FPSBoost, NoParticles, NoClouds, FastGraphics, NoShadows, NoBiomeBlend,
LowEntityDistance, UnlimitedFPS, NoVsync, NoSmoothLighting, DynamicFPS, RamCleaner, LowRenderDistance

**Klient (4):** ClickGUI, Theme (9 motywów kolorów), Notifications, WindowTitle

## Uwagi
- Wszystkie efekty widzisz tylko ty, bo to mod po stronie klienta.
- Target ESP nie świeci przez ściany. Pokazuje tylko gracza, którego bijesz.
- Spotify: na Windows mod czyta tytuł okna aplikacji Spotify (nie musisz się logować).
  Na Linuxie potrzebny jest `playerctl`.
- Jeśli `gradlew build` zgłosi błąd wersji, sprawdź aktualne wersje na https://fabricmc.net/develop
  i popraw je w `gradle.properties`.
