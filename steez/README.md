# Steez Client v0.5 (Fabric, Minecraft 1.21.11)

118 modul (HUD, Stats, Utility, Visual, Chat), Steez Hub GUI, 10 karakter, Donut Room, Spotify HUD + Sky Lyrics, logó a nametagen és a chatben.

- **Menü (Steez Hub):** Jobb Shift – gépelj a keresőbe, kattints egy csempére a kapcsoláshoz, jobb klikk / három pont = beállítások.
- **Logó a neved mellett:** HUD kártya + a fejed fölött lebegő nametag (F5 / harmadik személyű nézet), a tab listában és a chatben is.
  Ha a képlogó nem látszik a szövegekben, a *Logo Style* modulban kapcsold be a "Text badge" beállítást ([SC] jelvény).
  Mások is lássák: írd be a neved a `users.txt` fájlba (repo gyökér, soronként egy név).
- **Characters:** 10 karakter (Tung Tung Sahur, Tralalero, Bombardiro, Cappuccino, Steez, Neon, Ghost, Ember, Frost, Toxic) 3D előnézettel;
  saját skin: 64x64 PNG a `.minecraft/config/steezclient/skins` mappába, majd Reload.
- **Donut Room:** licit-szoba. Válaszd ki a tárgyat (vagy a kezedben lévőt), állítsd be a min. licitet, a worth-ot (értéket), a lépcsőt és az időzítőt;
  vezesd be a licitálókat – mutatja ki vezet, a következő minimumot és hogy a licit hány %-a a worth-nak. HUD-on is látszik.
  Opcionálisan felismeri a "Név bid 5k" jellegű chat-üzeneteket.
- **Spotify HUD + Sky Lyrics:** a lejátszott számot a Spotify asztali appból olvassa (Windows: ablakcím, macOS: osascript, Linux: playerctl),
  a szinkronizált dalszöveget a lrclib.net szolgáltatásból tölti le, és az ég felé lebegő sorokként mutatja a képernyő tetején.
  Finomhangolás játék közben: `[` és `]` gomb (±0,5 mp).
- **Waypoint:** B = lerak, N = töröl. **Zoom:** C. **HUD Editor:** a Hub-ban, az elemeket egérrel húzhatod.

## Build
`gradle build` → `build/libs/steez-client-*.jar`

## v0.6 változások
- Eltávolítva: item-számlálók (totem/pearl/gapple/crystal/arrow/obsidian), az összes *Warning* modul, Combo Alert, Armor Break Notify, Armor/Total Armor/Armor Bar, Held/Offhand Item, Free Slots.
- +58 vizuális modul (Visuals.java): 12 sky, 3 aurora, csillagok, felhők, hold/nap, synthwave, eső/hó/szirmok/szentjánosbogarak/parázs/buborék, Matrix, glass frame, motion blur (közelítés), speed lines stb.
- **Particle Aura**: 17 részecske-típus × 6 alakzat (gyűrű, spirál, glória, szárnyak, keringés, felhő).
- **Custom Cape**: 10 generált cape stílus.
- Sky Lyrics: folyamatos ív-szalag, a Spotify HUD alatt az aktuális (zöld) és következő (fehér) sor.
- Donut Room HUD: item-foglalat (bal/jobb/fent), licit-progress a worth-höz, időzítősáv, licit-előzmények.
- HUD Style: *Glass* kapcsoló (üveges panelek). A tab/chat logó mindig látszik, a saját neveden is.
