# Integrationsinventar (generiert)

Erzeugen: `python3 unknown-nova/tools/inventory.py`; Aktualität: `--check`.

**Kein Portierungs- oder Funktionsnachweis.** Klassen, Einstellungsdeklarationen, Imports, Quellhashes, Build-Manifeste und Mixin-Zielausdrücke stehen in `inventory.json`. Gleichnamige Funktionen sind nur Vergleichskandidaten. Helper werden nicht als Module gezählt. Donut nutzt Settings/Controller statt derselben Modularchitektur. Dynamische und geerbte Einstellungen sowie indirekte Abhängigkeiten bleiben manuell zu prüfen.

## Quellenumfang

Unknown Nova registriert 120 Module. Statisch erkannte, aber unregistrierte Quellklassen sind keine zusätzlichen nutzbaren Funktionen.

| Quelle | MC | Module (statisch erkannt) | Settings-Gruppen | Support-Dateien |
|---|---|---:|---:|---:|
| unknown-nova | 26.2 | 121 | 0 | 132 |
| donut | 1.21.11 | 0 | 21 | 5 |
| meteor | 26.3 | 170 | 0 | 26 |
| liquidbounce | 26.3 | 238 | 0 | 467 |

## Vergleichskandidaten und Portierungsstand

`not-ported` bedeutet ausdrücklich: nicht integriert, auch bei vorhandenem Namensäquivalent. Begrenzte Spieltests sind separat in VALIDATION.md dokumentiert; keine vollständige Funktionsabnahme.

| Quelle | Klasse/Settings-Gruppe | Kandidat in Nova | Portstatus |
|---|---|---|---|
| unknown-nova | `HiveMapModule` | hive-map | base-registered-unverified |
| unknown-nova | `HotkeysModule` | hotkeys | base-registered-unverified |
| unknown-nova | `HudModule` | hud | base-registered-unverified |
| unknown-nova | `PerformanceModule` | performance | base-registered-unverified |
| unknown-nova | `ProgressHudModule` | progress-hud | base-registered-unverified |
| unknown-nova | `RadarModule` | radar | base-registered-unverified |
| unknown-nova | `RegionMapModule` | region-map | base-registered-unverified |
| unknown-nova | `SpotifyHudModule` | spotify-hud | base-registered-unverified |
| unknown-nova | `AimAssistModule` | aim-assist | base-registered-unverified |
| unknown-nova | `AutoInvTotemModule` | autoinvtotem | base-registered-unverified |
| unknown-nova | `CrystalAuraModule` | crystal-aura | base-registered-unverified |
| unknown-nova | `CrystalMacroModule` | crystal-macro | base-registered-unverified |
| unknown-nova | `CrystalOptimizerModule` | crystal-optimizer | base-registered-unverified |
| unknown-nova | `FastXpModule` | fastxp | base-registered-unverified |
| unknown-nova | `FriendGuardModule` | friend-guard | base-registered-unverified |
| unknown-nova | `HoverTotemModule` | hovertotem | base-registered-unverified |
| unknown-nova | `KillAuraModule` | kill-aura | base-registered-unverified |
| unknown-nova | `MaceModule` | mace | base-registered-unverified |
| unknown-nova | `ShieldBreakerModule` | shield-breaker | base-registered-unverified |
| unknown-nova | `SingleAnchorMacroModule` | anchor-macro | base-registered-unverified |
| unknown-nova | `SpearLungeModule` | spear-swap | base-registered-unverified |
| unknown-nova | `TriggerbotModule` | triggerbot | base-registered-unverified |
| unknown-nova | `WTapRecodeModule` | w-tap-recode | base-registered-unverified |
| unknown-nova | `AirStuckModule` | air-stuck | base-registered-unverified |
| unknown-nova | `AmethystBypassModule` | amethyst-bypass | base-registered-unverified |
| unknown-nova | `AntiAfkModule` | anti-afk | base-registered-unverified |
| unknown-nova | `AntiTrapModule` | anti-trap | base-registered-unverified |
| unknown-nova | `AntiVanishModule` | anti-vanish | base-registered-unverified |
| unknown-nova | `AutoClickerModule` | auto-clicker | base-registered-unverified |
| unknown-nova | `AutoEatModule` | auto-eat | base-registered-unverified |
| unknown-nova | `AutoReconnectModule` | auto-reconnect | base-registered-unverified |
| unknown-nova | `AutoRelogModule` | auto-relog | base-registered-unverified |
| unknown-nova | `AutoReplenishModule` | auto-replenish | base-registered-unverified |
| unknown-nova | `AutoRespawnModule` | auto-respawn | base-registered-unverified |
| unknown-nova | `BuilderModule` | builder | base-registered-unverified |
| unknown-nova | `ChatMacroModule` | chat-macro | base-registered-unverified |
| unknown-nova | `CoordSnapperModule` | coord-snapper | base-registered-unverified |
| unknown-nova | `DonutNoFallModule` | donut-nofall | base-registered-unverified |
| unknown-nova | `FakeStats` | fake-stats | base-registered-unverified |
| unknown-nova | `FreecamModule` | freecam | base-registered-unverified |
| unknown-nova | `HomeMetaModule` | home-meta | base-registered-unverified |
| unknown-nova | `LegitAutoToolModule` | legit-auto-tool | base-registered-unverified |
| unknown-nova | `NameProtectModule` | name-protect | base-registered-unverified |
| unknown-nova | `NetheriteFinderModule` | netherite-finder | base-registered-unverified |
| unknown-nova | `NoInvLeakModule` | no-inv-leak | base-registered-unverified |
| unknown-nova | `PlayerBypassModule` | player-bypass | base-registered-unverified |
| unknown-nova | `PlayerDetectionModule` | player-detection | base-registered-unverified |
| unknown-nova | `QuantumModule` | quantum | base-registered-unverified |
| unknown-nova | `RenderDistanceToggleModule` | render-distance-toggle | base-registered-unverified |
| unknown-nova | `RenderUtilModule` | render-util | base-registered-unverified |
| unknown-nova | `RiptideModule` | — | unregistered-source |
| unknown-nova | `SkinChangeModule` | skin-change | base-registered-unverified |
| unknown-nova | `SlowSwingModule` | slow-swing | base-registered-unverified |
| unknown-nova | `SpamModule` | spam | base-registered-unverified |
| unknown-nova | `SpawnerProtectModule` | spawner-protect | base-registered-unverified |
| unknown-nova | `SpeedMineModule` | speed-mine | base-registered-unverified |
| unknown-nova | `StaffListModule` | staff-list | base-registered-unverified |
| unknown-nova | `TridentUtilModule` | trident-util | base-registered-unverified |
| unknown-nova | `WeatherNotifierModule` | weather-notifier | base-registered-unverified |
| unknown-nova | `AirJumpModule` | air-jump | base-registered-unverified |
| unknown-nova | `AntiVoidModule` | anti-void | base-registered-unverified |
| unknown-nova | `AutoJumpModule` | auto-jump | base-registered-unverified |
| unknown-nova | `AutoWalkModule` | auto-walk | base-registered-unverified |
| unknown-nova | `BoatFlyModule` | boat-fly | base-registered-unverified |
| unknown-nova | `BoatNoclipModule` | boat-noclip | base-registered-unverified |
| unknown-nova | `ClickTpModule` | click-tp | base-registered-unverified |
| unknown-nova | `ElytraFlyModule` | elytra-fly | base-registered-unverified |
| unknown-nova | `ElytraSwapModule` | elytra-swap | base-registered-unverified |
| unknown-nova | `EntityControlModule` | entity-control | base-registered-unverified |
| unknown-nova | `EntitySpeedModule` | entity-speed | base-registered-unverified |
| unknown-nova | `FastClimbModule` | fast-climb | base-registered-unverified |
| unknown-nova | `FlyModule` | fly | base-registered-unverified |
| unknown-nova | `JesusModule` | jesus | base-registered-unverified |
| unknown-nova | `NoJumpDelayModule` | no-jump-delay | base-registered-unverified |
| unknown-nova | `SneakModule` | sneak | base-registered-unverified |
| unknown-nova | `SpeedModule` | speed | base-registered-unverified |
| unknown-nova | `SpiderModule` | spider | base-registered-unverified |
| unknown-nova | `SprintModule` | sprint | base-registered-unverified |
| unknown-nova | `TridentBoostModule` | trident-boost | base-registered-unverified |
| unknown-nova | `AtmosphereModule` | atmosphere | base-registered-unverified |
| unknown-nova | `BlockEntityDebugModule` | block-entity-debug | base-registered-unverified |
| unknown-nova | `BlockEspModule` | block-esp | base-registered-unverified |
| unknown-nova | `BlockOverlayModule` | block-overlay | base-registered-unverified |
| unknown-nova | `ChunkScannerModule` | chunk-scanner | base-registered-unverified |
| unknown-nova | `ColorGradingModule` | color-grading | base-registered-unverified |
| unknown-nova | `CustomCrosshairModule` | custom-crosshair | base-registered-unverified |
| unknown-nova | `CustomFovModule` | custom-fov | base-registered-unverified |
| unknown-nova | `CustomGlintModule` | custom-glint | base-registered-unverified |
| unknown-nova | `EspModule` | esp | base-registered-unverified |
| unknown-nova | `FloatingRelicsModule` | floating-relics | base-registered-unverified |
| unknown-nova | `FreelookModule` | freelook | base-registered-unverified |
| unknown-nova | `FullbrightModule` | fullbright | base-registered-unverified |
| unknown-nova | `HandAuraModule` | hand-aura | base-registered-unverified |
| unknown-nova | `HandsModule` | hand-pose | base-registered-unverified |
| unknown-nova | `HitParticlesModule` | hit-particles | base-registered-unverified |
| unknown-nova | `HoleEspModule` | hole-esp | base-registered-unverified |
| unknown-nova | `ItemEspModule` | item-esp | base-registered-unverified |
| unknown-nova | `JumpCirclesModule` | jump-circles | base-registered-unverified |
| unknown-nova | `LightEspModule` | light-debug | base-registered-unverified |
| unknown-nova | `LowHealthWarningModule` | low-health-warning | base-registered-unverified |
| unknown-nova | `MotionBlurModule` | motion-blur | base-registered-unverified |
| unknown-nova | `NametagsModule` | nametags | base-registered-unverified |
| unknown-nova | `NoRenderModule` | no-render | base-registered-unverified |
| unknown-nova | `PearlTrajectoryModule` | pearl-trajectory | base-registered-unverified |
| unknown-nova | `PrimeChunkFinderModule` | prime-chunk-finder | base-registered-unverified |
| unknown-nova | `RelicParticlesModule` | particles | base-registered-unverified |
| unknown-nova | `ShaderEspModule` | glow-esp | base-registered-unverified |
| unknown-nova | `SpawnerNametagsModule` | spawner-nametags | base-registered-unverified |
| unknown-nova | `SpawnerNotifierModule` | spawner-notifier | base-registered-unverified |
| unknown-nova | `SpectralHoodModule` | pharaoh-headdress | base-registered-unverified |
| unknown-nova | `StorageEspModule` | storage-esp | base-registered-unverified |
| unknown-nova | `SusChunkFinderModule` | sus-chunk-finder | base-registered-unverified |
| unknown-nova | `SwingAnimationModule` | swing-animation | base-registered-unverified |
| unknown-nova | `TargetEspModule` | target-esp | base-registered-unverified |
| unknown-nova | `TimeChangerModule` | time-changer | base-registered-unverified |
| unknown-nova | `TotemSpiritModule` | totem-spirit | base-registered-unverified |
| unknown-nova | `TracersModule` | tracers | base-registered-unverified |
| unknown-nova | `TrajectoriesModule` | trajectories | base-registered-unverified |
| unknown-nova | `XrayModule` | xray | base-registered-unverified |
| unknown-nova | `ZoomModule` | zoom | base-registered-unverified |
| unknown-nova | `CharacterModule` | character-3d | base-registered-unverified |
| donut | `AimAssistSettings` | aim-assist | not-ported |
| donut | `AmethystSettings` | — | not-ported |
| donut | `AnchorMacroSettings` | anchor-macro | not-ported |
| donut | `AutoBuilderSettings` | — | not-ported |
| donut | `AutoTotemSettings` | — | not-ported |
| donut | `BlockEspSettings` | block-esp | not-ported |
| donut | `ChunkFinderSettings` | — | not-ported |
| donut | `CrystalAuraSettings` | crystal-aura | not-ported |
| donut | `FlySettings` | fly | not-ported |
| donut | `FreecamSettings` | freecam | not-ported |
| donut | `FullbrightSettings` | fullbright | partial-port-unverified |
| donut | `HotbarSettings` | — | not-ported |
| donut | `LightDebugSettings` | light-debug | not-ported |
| donut | `NameHiderSettings` | — | not-ported |
| donut | `PlayerEspSettings` | — | not-ported |
| donut | `ProgressBarSettings` | progress-hud | partial-port-unverified |
| donut | `ProgressTimerSettings` | progress-hud | partial-port-unverified |
| donut | `SoundDetectorSettings` | — | not-ported |
| donut | `StaffDetectorSettings` | — | not-ported |
| donut | `TimeChangerSettings` | time-changer | not-ported |
| donut | `TriggerbotSettings` | triggerbot | not-ported |
| meteor | `AnchorAura` | — | not-ported |
| meteor | `AntiAnchor` | — | not-ported |
| meteor | `AntiAnvil` | — | not-ported |
| meteor | `AntiBed` | — | not-ported |
| meteor | `ArrowDodge` | — | not-ported |
| meteor | `AttributeSwap` | — | not-ported |
| meteor | `AutoAnvil` | — | not-ported |
| meteor | `AutoArmor` | — | not-ported |
| meteor | `AutoCity` | — | not-ported |
| meteor | `AutoEXP` | — | not-ported |
| meteor | `AutoLog` | — | not-ported |
| meteor | `AutoTotem` | — | not-ported |
| meteor | `AutoTrap` | — | not-ported |
| meteor | `AutoWeapon` | — | not-ported |
| meteor | `AutoWeb` | — | not-ported |
| meteor | `BedAura` | — | not-ported |
| meteor | `BowAimbot` | — | not-ported |
| meteor | `BowSpam` | — | not-ported |
| meteor | `Burrow` | — | not-ported |
| meteor | `Criticals` | — | not-ported |
| meteor | `CrystalAura` | crystal-aura | not-ported |
| meteor | `Hitboxes` | — | not-ported |
| meteor | `HoleFiller` | — | not-ported |
| meteor | `KillAura` | kill-aura | not-ported |
| meteor | `Offhand` | — | not-ported |
| meteor | `Quiver` | — | not-ported |
| meteor | `SelfAnvil` | — | not-ported |
| meteor | `SelfTrap` | — | not-ported |
| meteor | `SelfWeb` | — | not-ported |
| meteor | `Surround` | — | not-ported |
| meteor | `AntiPacketKick` | — | not-ported |
| meteor | `AutoReconnect` | auto-reconnect | not-ported |
| meteor | `BetterBeacons` | — | not-ported |
| meteor | `BetterChat` | — | not-ported |
| meteor | `BookBot` | — | not-ported |
| meteor | `DiscordPresence` | — | not-ported |
| meteor | `InventoryTweaks` | — | not-ported |
| meteor | `MessageAura` | — | not-ported |
| meteor | `Notebot` | — | not-ported |
| meteor | `Notifier` | — | not-ported |
| meteor | `PacketCanceller` | — | not-ported |
| meteor | `PacketLogger` | — | not-ported |
| meteor | `ServerSpoof` | — | not-ported |
| meteor | `SoundBlocker` | — | not-ported |
| meteor | `Spam` | spam | not-ported |
| meteor | `Swarm` | — | not-ported |
| meteor | `AirJump` | air-jump | partial-port-unverified |
| meteor | `Anchor` | — | not-ported |
| meteor | `AntiVoid` | anti-void | partial-port-unverified |
| meteor | `AutoJump` | auto-jump | not-ported |
| meteor | `AutoWalk` | auto-walk | not-ported |
| meteor | `AutoWasp` | — | not-ported |
| meteor | `Blink` | — | not-ported |
| meteor | `ClickTP` | click-tp | not-ported |
| meteor | `ElytraBoost` | — | not-ported |
| meteor | `EntityControl` | entity-control | not-ported |
| meteor | `FastClimb` | fast-climb | partial-port-unverified |
| meteor | `Flight` | — | not-ported |
| meteor | `GUIMove` | — | not-ported |
| meteor | `HighJump` | — | not-ported |
| meteor | `Jesus` | jesus | not-ported |
| meteor | `LongJump` | — | not-ported |
| meteor | `NoFall` | — | not-ported |
| meteor | `NoSlow` | — | not-ported |
| meteor | `Parkour` | auto-jump | partial-port-unverified |
| meteor | `ReverseStep` | — | not-ported |
| meteor | `SafeWalk` | — | not-ported |
| meteor | `Scaffold` | — | not-ported |
| meteor | `Slippy` | — | not-ported |
| meteor | `Sneak` | sneak | not-ported |
| meteor | `Spider` | spider | not-ported |
| meteor | `Sprint` | sprint | not-ported |
| meteor | `Step` | — | not-ported |
| meteor | `TridentBoost` | trident-boost | not-ported |
| meteor | `Velocity` | — | not-ported |
| meteor | `ElytraFly` | elytra-fly | not-ported |
| meteor | `Speed` | speed | not-ported |
| meteor | `AirPlace` | — | not-ported |
| meteor | `AntiAFK` | anti-afk | partial-port-unverified |
| meteor | `AntiHunger` | — | not-ported |
| meteor | `AutoClicker` | auto-clicker | not-ported |
| meteor | `AutoEat` | auto-eat | not-ported |
| meteor | `AutoFish` | — | not-ported |
| meteor | `AutoGap` | — | not-ported |
| meteor | `AutoMend` | — | not-ported |
| meteor | `AutoReplenish` | auto-replenish | not-ported |
| meteor | `AutoRespawn` | auto-respawn | partial-port-unverified |
| meteor | `AutoTool` | — | not-ported |
| meteor | `BreakDelay` | — | not-ported |
| meteor | `ChestSwap` | — | not-ported |
| meteor | `EXPThrower` | — | not-ported |
| meteor | `FakePlayer` | — | not-ported |
| meteor | `FastUse` | — | not-ported |
| meteor | `GhostHand` | — | not-ported |
| meteor | `InstantRebreak` | — | not-ported |
| meteor | `LiquidInteract` | — | not-ported |
| meteor | `MiddleClickExtra` | — | not-ported |
| meteor | `Multitask` | — | not-ported |
| meteor | `NameProtect` | name-protect | not-ported |
| meteor | `NoInteract` | — | not-ported |
| meteor | `NoMiningTrace` | — | not-ported |
| meteor | `NoRotate` | — | not-ported |
| meteor | `NoStatusEffects` | — | not-ported |
| meteor | `Portals` | — | not-ported |
| meteor | `PotionSaver` | — | not-ported |
| meteor | `Reach` | — | not-ported |
| meteor | `Rotation` | — | not-ported |
| meteor | `SpeedMine` | — | not-ported |
| meteor | `BetterTab` | — | not-ported |
| meteor | `BetterTooltips` | — | not-ported |
| meteor | `BlockSelection` | — | not-ported |
| meteor | `Blur` | — | not-ported |
| meteor | `BossStack` | — | not-ported |
| meteor | `Breadcrumbs` | — | not-ported |
| meteor | `BreakIndicators` | — | not-ported |
| meteor | `CameraTweaks` | — | not-ported |
| meteor | `Chams` | — | not-ported |
| meteor | `CityESP` | — | not-ported |
| meteor | `ESP` | esp | not-ported |
| meteor | `EntityOwner` | — | not-ported |
| meteor | `FreeLook` | freelook | not-ported |
| meteor | `Freecam` | freecam | not-ported |
| meteor | `Fullbright` | fullbright | not-ported |
| meteor | `HandView` | — | not-ported |
| meteor | `HoleESP` | hole-esp | not-ported |
| meteor | `ItemHighlight` | — | not-ported |
| meteor | `ItemPhysics` | — | not-ported |
| meteor | `LightOverlay` | — | not-ported |
| meteor | `LogoutSpots` | — | not-ported |
| meteor | `Nametags` | nametags | not-ported |
| meteor | `NoRender` | no-render | not-ported |
| meteor | `PopChams` | — | not-ported |
| meteor | `StorageESP` | storage-esp | not-ported |
| meteor | `TimeChanger` | time-changer | not-ported |
| meteor | `Tracers` | tracers | not-ported |
| meteor | `Trail` | — | not-ported |
| meteor | `Trajectories` | trajectories | not-ported |
| meteor | `TunnelESP` | — | not-ported |
| meteor | `VoidESP` | — | not-ported |
| meteor | `WallHack` | — | not-ported |
| meteor | `WaypointsModule` | — | not-ported |
| meteor | `WeatherChanger` | — | not-ported |
| meteor | `Xray` | xray | not-ported |
| meteor | `Zoom` | zoom | partial-port-unverified |
| meteor | `BlockESP` | block-esp | not-ported |
| meteor | `Marker` | — | not-ported |
| meteor | `Ambience` | — | not-ported |
| meteor | `AutoBreed` | — | not-ported |
| meteor | `AutoBrewer` | — | not-ported |
| meteor | `AutoMount` | — | not-ported |
| meteor | `AutoNametag` | — | not-ported |
| meteor | `AutoShearer` | — | not-ported |
| meteor | `AutoSign` | — | not-ported |
| meteor | `AutoSmelter` | — | not-ported |
| meteor | `BuildHeight` | — | not-ported |
| meteor | `Collisions` | — | not-ported |
| meteor | `EChestFarmer` | — | not-ported |
| meteor | `EndermanLook` | — | not-ported |
| meteor | `Excavator` | — | not-ported |
| meteor | `Flamethrower` | — | not-ported |
| meteor | `HighwayBuilder` | — | not-ported |
| meteor | `InfinityMiner` | — | not-ported |
| meteor | `LiquidFiller` | — | not-ported |
| meteor | `NoGhostBlocks` | — | not-ported |
| meteor | `Nuker` | — | not-ported |
| meteor | `PacketMine` | — | not-ported |
| meteor | `SpawnProofer` | — | not-ported |
| meteor | `StashFinder` | — | not-ported |
| meteor | `Timer` | — | not-ported |
| meteor | `VeinMiner` | — | not-ported |
| liquidbounce | `ModuleAimbot` | — | not-ported |
| liquidbounce | `ModuleAutoLeave` | — | not-ported |
| liquidbounce | `ModuleAutoRod` | — | not-ported |
| liquidbounce | `ModuleAutoShoot` | — | not-ported |
| liquidbounce | `ModuleAutoWeapon` | — | not-ported |
| liquidbounce | `ModuleFakeLag` | — | not-ported |
| liquidbounce | `ModuleHitbox` | — | not-ported |
| liquidbounce | `ModuleKeepSprint` | — | not-ported |
| liquidbounce | `ModuleMaceKill` | — | not-ported |
| liquidbounce | `ModuleNoMissCooldown` | — | not-ported |
| liquidbounce | `ModuleSuperKnockback` | — | not-ported |
| liquidbounce | `ModuleSwordBlock` | — | not-ported |
| liquidbounce | `ModuleTickBase` | — | not-ported |
| liquidbounce | `ModuleAutoBow` | — | not-ported |
| liquidbounce | `ModuleDroneControl` | — | not-ported |
| liquidbounce | `ModuleProjectileAimbot` | — | not-ported |
| liquidbounce | `ModuleAutoArmor` | — | not-ported |
| liquidbounce | `ModuleAutoClicker` | auto-clicker | not-ported |
| liquidbounce | `ModuleTriggerBot` | triggerbot | not-ported |
| liquidbounce | `ModuleBacktrack` | — | not-ported |
| liquidbounce | `ModuleCriticals` | — | not-ported |
| liquidbounce | `ModuleCrystalAura` | crystal-aura | not-ported |
| liquidbounce | `ModuleElytraTarget` | — | not-ported |
| liquidbounce | `ModuleKillAura` | kill-aura | not-ported |
| liquidbounce | `ModuleSpearKill` | — | not-ported |
| liquidbounce | `ModuleTpAura` | — | not-ported |
| liquidbounce | `ModuleVelocity` | — | not-ported |
| liquidbounce | `ModuleAbortBreaking` | — | not-ported |
| liquidbounce | `ModuleAntiHunger` | — | not-ported |
| liquidbounce | `ModuleAntiReducedDebugInfo` | — | not-ported |
| liquidbounce | `ModuleClip` | — | not-ported |
| liquidbounce | `ModuleDamage` | — | not-ported |
| liquidbounce | `ModuleExtendedFirework` | — | not-ported |
| liquidbounce | `ModuleGhostHand` | — | not-ported |
| liquidbounce | `ModuleKick` | — | not-ported |
| liquidbounce | `ModuleMoreCarry` | — | not-ported |
| liquidbounce | `ModuleMultiActions` | — | not-ported |
| liquidbounce | `ModuleNameCollector` | — | not-ported |
| liquidbounce | `ModuleNoPitchLimit` | — | not-ported |
| liquidbounce | `ModuleOldRegen` | — | not-ported |
| liquidbounce | `ModulePingSpoof` | — | not-ported |
| liquidbounce | `ModulePlugins` | — | not-ported |
| liquidbounce | `ModulePortalMenu` | — | not-ported |
| liquidbounce | `ModuleResetVL` | — | not-ported |
| liquidbounce | `ModuleSleepWalker` | — | not-ported |
| liquidbounce | `ModuleTeleportReach` | — | not-ported |
| liquidbounce | `ModuleVehicleOneHit` | — | not-ported |
| liquidbounce | `ModuleYggdrasilSignatureFix` | — | not-ported |
| liquidbounce | `ModuleDisabler` | — | not-ported |
| liquidbounce | `ModuleDupe` | — | not-ported |
| liquidbounce | `ModulePhase` | — | not-ported |
| liquidbounce | `ModuleServerCrasher` | — | not-ported |
| liquidbounce | `ModuleDankBobbing` | — | not-ported |
| liquidbounce | `ModuleDerp` | — | not-ported |
| liquidbounce | `ModuleHandDerp` | — | not-ported |
| liquidbounce | `ModuleSkinDerp` | — | not-ported |
| liquidbounce | `ModuleTwerk` | — | not-ported |
| liquidbounce | `ModuleVomit` | — | not-ported |
| liquidbounce | `ModuleNotebot` | — | not-ported |
| liquidbounce | `ModuleAntiCheatDetect` | — | not-ported |
| liquidbounce | `ModuleAntiStaff` | — | not-ported |
| liquidbounce | `ModuleAutoAccount` | — | not-ported |
| liquidbounce | `ModuleAutoChatGame` | — | not-ported |
| liquidbounce | `ModuleAutoConfig` | — | not-ported |
| liquidbounce | `ModuleAutoPearl` | — | not-ported |
| liquidbounce | `ModuleBetterTab` | — | not-ported |
| liquidbounce | `ModuleBetterTitle` | — | not-ported |
| liquidbounce | `ModuleBookBot` | — | not-ported |
| liquidbounce | `ModuleEasyPearl` | — | not-ported |
| liquidbounce | `ModuleElytraSwap` | elytra-swap | not-ported |
| liquidbounce | `ModuleFlagCheck` | — | not-ported |
| liquidbounce | `ModuleGUICloser` | — | not-ported |
| liquidbounce | `ModuleInventoryTracker` | — | not-ported |
| liquidbounce | `ModuleItemScroller` | — | not-ported |
| liquidbounce | `ModuleMacros` | — | not-ported |
| liquidbounce | `ModuleMiddleClickAction` | — | not-ported |
| liquidbounce | `ModuleNotifier` | — | not-ported |
| liquidbounce | `ModulePacketLogger` | — | not-ported |
| liquidbounce | `ModuleSpammer` | — | not-ported |
| liquidbounce | `ModuleTargetLock` | — | not-ported |
| liquidbounce | `ModuleTeams` | — | not-ported |
| liquidbounce | `ModuleTextFieldProtect` | — | not-ported |
| liquidbounce | `ModuleAntiBot` | — | not-ported |
| liquidbounce | `ModuleBetterChat` | — | not-ported |
| liquidbounce | `ModuleDebugRecorder` | — | not-ported |
| liquidbounce | `ModuleNameProtect` | name-protect | not-ported |
| liquidbounce | `ModuleReportHelper` | — | not-ported |
| liquidbounce | `ModuleAirJump` | air-jump | partial-port-unverified |
| liquidbounce | `ModuleAnchor` | — | not-ported |
| liquidbounce | `ModuleAntiBounce` | — | not-ported |
| liquidbounce | `ModuleAntiLevitation` | — | not-ported |
| liquidbounce | `ModuleAvoidHazards` | — | not-ported |
| liquidbounce | `ModuleBlockBounce` | — | not-ported |
| liquidbounce | `ModuleBlockWalk` | — | not-ported |
| liquidbounce | `ModuleElytraRecast` | — | not-ported |
| liquidbounce | `ModuleEntityControl` | entity-control | not-ported |
| liquidbounce | `ModuleFreeze` | — | not-ported |
| liquidbounce | `ModuleNoClip` | — | not-ported |
| liquidbounce | `ModuleNoJumpDelay` | no-jump-delay | not-ported |
| liquidbounce | `ModuleNoPose` | — | not-ported |
| liquidbounce | `ModuleNoPush` | — | not-ported |
| liquidbounce | `ModuleParkour` | — | not-ported |
| liquidbounce | `ModuleSafeWalk` | — | not-ported |
| liquidbounce | `ModuleSnapTap` | — | not-ported |
| liquidbounce | `ModuleSneak` | sneak | not-ported |
| liquidbounce | `ModuleSprint` | sprint | not-ported |
| liquidbounce | `ModuleStrafe` | — | not-ported |
| liquidbounce | `ModuleTargetStrafe` | — | not-ported |
| liquidbounce | `ModuleTridentBoost` | trident-boost | not-ported |
| liquidbounce | `ModuleVehicleBoost` | — | not-ported |
| liquidbounce | `ModuleVehicleControl` | — | not-ported |
| liquidbounce | `ModuleAutoDodge` | — | not-ported |
| liquidbounce | `ModuleElytraFly` | elytra-fly | not-ported |
| liquidbounce | `ModuleFly` | fly | not-ported |
| liquidbounce | `ModuleHighJump` | — | not-ported |
| liquidbounce | `ModuleInventoryMove` | — | not-ported |
| liquidbounce | `ModuleLiquidWalk` | — | not-ported |
| liquidbounce | `ModuleLongJump` | — | not-ported |
| liquidbounce | `ModuleNoSlow` | — | not-ported |
| liquidbounce | `ModuleNoWeb` | — | not-ported |
| liquidbounce | `ModuleSpeed` | speed | not-ported |
| liquidbounce | `ModuleSpider` | spider | not-ported |
| liquidbounce | `ModuleReverseStep` | — | not-ported |
| liquidbounce | `ModuleStep` | — | not-ported |
| liquidbounce | `ModuleTerrainSpeed` | — | not-ported |
| liquidbounce | `ModuleAntiAFK` | anti-afk | not-ported |
| liquidbounce | `ModuleAntiExploit` | — | not-ported |
| liquidbounce | `ModuleAutoBreak` | — | not-ported |
| liquidbounce | `ModuleAutoCrafter` | — | not-ported |
| liquidbounce | `ModuleAutoFish` | — | not-ported |
| liquidbounce | `ModuleAutoRespawn` | auto-respawn | partial-port-unverified |
| liquidbounce | `ModuleAutoWalk` | auto-walk | not-ported |
| liquidbounce | `ModuleAutoWindCharge` | — | not-ported |
| liquidbounce | `ModuleBlink` | — | not-ported |
| liquidbounce | `ModuleChestCleaner` | — | not-ported |
| liquidbounce | `ModuleEagle` | — | not-ported |
| liquidbounce | `ModuleFastExp` | — | not-ported |
| liquidbounce | `ModuleFastUse` | — | not-ported |
| liquidbounce | `ModuleNoBlockInteract` | — | not-ported |
| liquidbounce | `ModuleNoEntityInteract` | — | not-ported |
| liquidbounce | `ModuleNoRotateSet` | — | not-ported |
| liquidbounce | `ModuleNoSlotSet` | — | not-ported |
| liquidbounce | `ModulePotionSpoof` | — | not-ported |
| liquidbounce | `ModuleReach` | — | not-ported |
| liquidbounce | `ModuleReplenish` | — | not-ported |
| liquidbounce | `ModuleSmartEat` | — | not-ported |
| liquidbounce | `ModuleAntiVoid` | anti-void | not-ported |
| liquidbounce | `ModuleAutoBuff` | — | not-ported |
| liquidbounce | `ModuleAutoDeposit` | — | not-ported |
| liquidbounce | `ModuleAutoQueue` | — | not-ported |
| liquidbounce | `ModuleAutoShop` | — | not-ported |
| liquidbounce | `ModuleChestStealer` | — | not-ported |
| liquidbounce | `ModuleInventoryCleaner` | — | not-ported |
| liquidbounce | `ModuleNoFall` | — | not-ported |
| liquidbounce | `ModuleOffhand` | — | not-ported |
| liquidbounce | `ModuleAntiBlind` | — | not-ported |
| liquidbounce | `ModuleAspect` | — | not-ported |
| liquidbounce | `ModuleAutoF5` | — | not-ported |
| liquidbounce | `ModuleBedPlates` | — | not-ported |
| liquidbounce | `ModuleBetterInventory` | — | not-ported |
| liquidbounce | `ModuleBlockESP` | block-esp | not-ported |
| liquidbounce | `ModuleBlockOutline` | — | not-ported |
| liquidbounce | `ModuleBreadcrumbs` | — | not-ported |
| liquidbounce | `ModuleChams` | — | not-ported |
| liquidbounce | `ModuleClickGui` | — | not-ported |
| liquidbounce | `ModuleCombineMobs` | — | not-ported |
| liquidbounce | `ModuleCrystalView` | — | not-ported |
| liquidbounce | `ModuleDamageParticles` | — | not-ported |
| liquidbounce | `ModuleFreeCam` | freecam | not-ported |
| liquidbounce | `ModuleFreeLook` | freelook | not-ported |
| liquidbounce | `ModuleFullBright` | fullbright | not-ported |
| liquidbounce | `ModuleHoleESP` | hole-esp | not-ported |
| liquidbounce | `ModuleHud` | hud | not-ported |
| liquidbounce | `ModuleItemChams` | — | not-ported |
| liquidbounce | `ModuleItemESP` | item-esp | not-ported |
| liquidbounce | `ModuleItemTags` | — | not-ported |
| liquidbounce | `ModuleLogoffSpot` | — | not-ported |
| liquidbounce | `ModuleMobOwners` | — | not-ported |
| liquidbounce | `ModuleNewChunks` | — | not-ported |
| liquidbounce | `ModuleNoBob` | — | not-ported |
| liquidbounce | `ModuleNoFov` | — | not-ported |
| liquidbounce | `ModuleNoHurtCam` | — | not-ported |
| liquidbounce | `ModuleNoSwing` | — | not-ported |
| liquidbounce | `ModuleParticles` | particles | not-ported |
| liquidbounce | `ModuleProphuntESP` | — | not-ported |
| liquidbounce | `ModuleProtectionZones` | — | not-ported |
| liquidbounce | `ModuleQuickPerspectiveSwap` | — | not-ported |
| liquidbounce | `ModuleRadar` | radar | not-ported |
| liquidbounce | `ModuleSilentHotbar` | — | not-ported |
| liquidbounce | `ModuleSkinChanger` | — | not-ported |
| liquidbounce | `ModuleSmoothCamera` | — | not-ported |
| liquidbounce | `ModuleStorageESP` | storage-esp | not-ported |
| liquidbounce | `ModuleTNTTimer` | — | not-ported |
| liquidbounce | `ModuleTracers` | tracers | not-ported |
| liquidbounce | `ModuleTrueSight` | — | not-ported |
| liquidbounce | `ModuleVoidESP` | — | not-ported |
| liquidbounce | `ModuleXRay` | xray | not-ported |
| liquidbounce | `ModuleZoom` | zoom | not-ported |
| liquidbounce | `ModuleCameraClip` | — | not-ported |
| liquidbounce | `ModuleCrosshair` | — | not-ported |
| liquidbounce | `ModuleCustomAmbience` | time-changer | partial-port-unverified |
| liquidbounce | `ModuleDebug` | — | not-ported |
| liquidbounce | `ModuleESP` | esp | not-ported |
| liquidbounce | `ModuleHats` | — | not-ported |
| liquidbounce | `ModuleHitFX` | — | not-ported |
| liquidbounce | `ModuleJumpEffect` | — | not-ported |
| liquidbounce | `ModuleMurderMystery` | — | not-ported |
| liquidbounce | `ModuleNametags` | nametags | not-ported |
| liquidbounce | `ModulePotionFX` | — | not-ported |
| liquidbounce | `ModuleTotemEffect` | — | not-ported |
| liquidbounce | `ModuleTrajectories` | trajectories | not-ported |
| liquidbounce | `ModuleWings` | — | not-ported |
| liquidbounce | `ModuleAirPlace` | — | not-ported |
| liquidbounce | `ModuleAutoDisable` | — | not-ported |
| liquidbounce | `ModuleAutoTool` | — | not-ported |
| liquidbounce | `ModuleBedDefender` | — | not-ported |
| liquidbounce | `ModuleBlockIn` | — | not-ported |
| liquidbounce | `ModuleBlockTrap` | — | not-ported |
| liquidbounce | `ModuleClutch` | — | not-ported |
| liquidbounce | `ModuleExtinguish` | — | not-ported |
| liquidbounce | `ModuleFastBreak` | — | not-ported |
| liquidbounce | `ModuleFastPlace` | — | not-ported |
| liquidbounce | `ModuleHoleFiller` | — | not-ported |
| liquidbounce | `ModuleLiquidFiller` | — | not-ported |
| liquidbounce | `ModuleLiquidPlace` | — | not-ported |
| liquidbounce | `ModuleNoInterpolation` | — | not-ported |
| liquidbounce | `ModuleNoSlowBreak` | — | not-ported |
| liquidbounce | `ModuleProjectilePuncher` | — | not-ported |
| liquidbounce | `ModuleStrongholdFinder` | — | not-ported |
| liquidbounce | `ModuleSurround` | — | not-ported |
| liquidbounce | `ModuleTimer` | — | not-ported |
| liquidbounce | `ModuleAutoBuild` | — | not-ported |
| liquidbounce | `ModuleAutoFarm` | — | not-ported |
| liquidbounce | `ModuleFucker` | — | not-ported |
| liquidbounce | `ModuleNuker` | — | not-ported |
| liquidbounce | `ModulePacketMine` | — | not-ported |
| liquidbounce | `ModuleScaffold` | — | not-ported |
| liquidbounce | `ModuleAutoTrap` | — | not-ported |

## Konfliktregeln

- Nur `BuiltinModuleProvider` registriert die Client-Basis. Upstream-Quellbäume sind keine Build-Eingaben; keine fremden Entrypoints/Registries/Mixins werden parallel geladen.
- Ein Namensmatch erlaubt kein automatisches Zusammenführen. Modi, Defaults, Paketverhalten und Deaktivierungs-/Restore-Verhalten zuerst vergleichen. IDs und existierende Einstellungs-IDs stabil halten.
- Right Shift öffnet die Oberfläche; H öffnet Hive Map; C ist Zoom. Alle weiteren Modul-Keys ungebunden lassen, bis individuelle Konflikte geprüft sind. Benutzerdefinierte Mehrfachbelegungen bleiben möglich und sind nicht automatisch aufgelöst.
- Air Jump: ein Modul mit Free/Double Jump statt separatem LiquidBounce-Modul. Maintain Level nur Free; Fly/Freecam/Fliegen/Gleiten/Fahrzeuge/Spectator sperren Sprünge. Anti Void/Spider/Fast Climb bleiben gesondert im Zusammenspiel zu testen.
- Donut 1.21.11, Meteor/LiquidBounce 26.3: fremde Mixin-Signaturen nie unverändert für 26.2 aktivieren. Zielausdrücke im JSON dienen nur zur Prüfung, nicht als Aussage über gleiches Injektionsverhalten.
- Interne Java-/Ressourcen-/Profilformatnamen bleiben vorerst kompatibel. Fabric blockiert paralleles Spectre ausdrücklich; keine Kompatibilitätszusage durch getrennte Config-Pfade.

## Identische Mixin-Zielausdrücke über Quellen hinweg

Syntaktische Kandidaten; importierte Kurzklassennamen sind nicht semantisch aufgelöst.

- `AbstractBoat.class`: unknown-nova: `MixinBoatNoclipAbstractBoat.java`, unknown-nova: `MixinEntityControlAbstractBoat.java`, meteor: `AbstractBoatMixin.java`
- `AbstractClientPlayer.class`: meteor: `AbstractClientPlayerAccessor.java`, meteor: `AbstractClientPlayerMixin.java`, liquidbounce: `MixinAbstractClientPlayer.java`
- `AbstractContainerScreen.class`: unknown-nova: `AccessorAbstractContainerScreen.java`, unknown-nova: `MixinNoInvLeakContainerScreen.java`, unknown-nova: `MixinVanillaUiContainer.java`, meteor: `AbstractContainerScreenAccessor.java`, meteor: `AbstractContainerScreenMixin.java`, liquidbounce: `MixinAbstractContainerScreen.java`, liquidbounce: `MixinSlotWidget.java`
- `AddressCheck.class`: meteor: `AddressCheckMixin.java`, liquidbounce: `MixinAddressCheck.java`
- `AttackRange.class`: meteor: `AttackRangeMixin.java`, liquidbounce: `MixinAttackRange.java`
- `AvatarRenderer.class`: unknown-nova: `MixinCharacterAvatarRenderer.java`, unknown-nova: `MixinPlayerRenderer.java`, unknown-nova: `MixinSpectralAvatarRenderer.java`, donut: `AvatarItemPrivacyMixin.java`, meteor: `AvatarRendererMixin.java`, liquidbounce: `MixinAvatarRenderer.java`
- `BannerRenderer.class`: meteor: `BannerRendererMixin.java`, liquidbounce: `MixinBannerRenderer.java`
- `BeaconRenderer.class`: meteor: `BeaconRendererMixin.java`, liquidbounce: `MixinBeaconRenderer.java`
- `Block.class`: unknown-nova: `MixinBlock.java`, meteor: `BlockMixin.java`, liquidbounce: `MixinBlock.java`
- `BlockBehaviour.class`: unknown-nova: `AccessorElytraFlyBlockBehaviour.java`, meteor: `BlockBehaviourAccessor.java`, meteor: `BlockBehaviourMixin.java`
- `BlockCollisions.class`: unknown-nova: `MixinJesusBlockCollisions.java`, meteor: `BlockCollisionsMixin.java`, liquidbounce: `MixinBlockCollisions.java`
- `BlockEntityRenderDispatcher.class`: unknown-nova: `MixinBlockEntityRenderDispatcher.java`, meteor: `BlockEntityRenderDispatcherMixin.java`, liquidbounce: `MixinBlockEntityRenderDispatcher.java`
- `BlockItem.class`: donut: `BlockItemAccessor.java`, meteor: `BlockItemMixin.java`
- `BossHealthOverlay.class`: unknown-nova: `MixinNameProtectBossHealthOverlay.java`, meteor: `BossHealthOverlayMixin.java`, liquidbounce: `MixinBossHealthOverlay.java`
- `BuiltInRegistries.class`: meteor: `BuiltInRegistriesMixin.java`, liquidbounce: `MixinBuiltInRegistries.java`
- `Camera.class`: unknown-nova: `MixinCamera.java`, unknown-nova: `MixinCustomFovGameRenderer.java`, donut: `CameraMixin.java`, meteor: `CameraMixin.java`, liquidbounce: `MixinCamera.java`
- `CapeLayer.class`: meteor: `CapeLayerMixin.java`, liquidbounce: `MixinCapeLayer.java`
- `ChatComponent.class`: meteor: `ChatComponentAccessor.java`, meteor: `ChatComponentMixin.java`, liquidbounce: `MixinChatComponent.java`, liquidbounce: `MixinChatComponentAccessor.java`
- `ChatListener.class`: meteor: `ChatListenerMixin.java`, liquidbounce: `MixinChatListener.java`
- `ClientClockManager.class`: unknown-nova: `MixinTimeChangerClientLevel.java`, liquidbounce: `MixinClientClockManager.java`
- `ClientInput.class`: unknown-nova: `AccessorMovementClientInput.java`, liquidbounce: `MixinClientInput.java`
- `ClientLevel.class`: unknown-nova: `AccessorAtmosphereClientLevel.java`, unknown-nova: `AccessorNetheriteClientLevel.java`, unknown-nova: `MixinClientLevel.java`, unknown-nova: `MixinNoRenderRainParticles.java`, donut: `BuilderClientLevelAccessor.java`, donut: `SoundDetectorClientSoundMixin.java`, donut: `TimeChangerClientLevelAccessor.java`, meteor: `ClientLevelMixin.java`, liquidbounce: `MixinClientLevel.java`, liquidbounce: `MixinClientLevelAccessor.java`
- `ClientPacketListener.class`: unknown-nova: `MixinBoatFlyClientPacketListener.java`, unknown-nova: `MixinClientPacketListener.java`, unknown-nova: `MixinNameProtectClientPacketListener.java`, unknown-nova: `MixinSpamClientPacketListener.java`, unknown-nova: `MixinSpawnerProtectClientPacketListener.java`, donut: `BaseFinderPacketMixin.java`, donut: `BuilderPacketMixin.java`, donut: `FlyAbilitiesMixin.java`, donut: `SoundDetectorPacketMixin.java`, donut: `StaffDetectorPacketMixin.java`, meteor: `ClientPacketListenerAccessor.java`, meteor: `ClientPacketListenerMixin.java`, liquidbounce: `MixinClientPacketListener.java`
- `CloudRenderer.class`: unknown-nova: `MixinAtmosphereCloudRenderer.java`, meteor: `CloudRendererMixin.java`
- `CommandSuggestions.class`: meteor: `CommandSuggestionsMixin.java`, liquidbounce: `MixinCommandSuggestions.java`
- `ConnectScreen.class`: meteor: `ConnectScreenMixin.java`, liquidbounce: `MixinConnectScreen.java`
- `Connection.class`: unknown-nova: `MixinClientConnection.java`, unknown-nova: `MixinProxyConnection.java`, unknown-nova: `MixinSprintConnection.java`, meteor: `ConnectionMixin.java`, liquidbounce: `MixinConnection.java`
- `CreativeModeInventoryScreen.class`: meteor: `CreativeModeInventoryScreenAccessor.java`, liquidbounce: `MixinCreativeModeInventoryScreenAccessor.java`
- `CustomHeadLayer.class`: meteor: `CustomHeadLayerMixin.java`, liquidbounce: `MixinCustomHeadLayer.java`
- `DeltaTracker.Timer.class`: meteor: `RenderTickCounterDynamicMixin.java`, liquidbounce: `MixinRenderTickCounter.java`
- `DisconnectedScreen.class`: meteor: `DisconnectedScreenMixin.java`, liquidbounce: `MixinDisconnectedScreen.java`
- `DownloadQueue.class`: meteor: `DownloadQueueMixin.java`, liquidbounce: `MixinDownloadQueue.java`
- `EnchantTableRenderer.class`: meteor: `EnchantTableRendererMixin.java`, liquidbounce: `MixinEnchantTableRenderer.java`
- `EndCrystalModel.class`: meteor: `EndCrystalModelMixin.java`, liquidbounce: `MixinEndCrystalModel.java`
- `EndCrystalRenderer.class`: meteor: `EndCrystalRendererMixin.java`, liquidbounce: `MixinEndCrystalRenderer.java`
- `Entity.class`: unknown-nova: `MixinElytraFlyEntity.java`, unknown-nova: `MixinEntity.java`, unknown-nova: `MixinEntityControlEntity.java`, unknown-nova: `MixinFlyEntity.java`, unknown-nova: `MixinJesusEntity.java`, meteor: `EntityAccessor.java`, meteor: `EntityMixin.java`, liquidbounce: `MixinEntity.java`, liquidbounce: `MixinEntityAccessor.java`
- `EntityFluidInteraction.class`: meteor: `EntityFluidInteractionMixin.java`, liquidbounce: `MixinEntityFluidInteraction.java`
- `EntityHitboxDebugRenderer.class`: meteor: `EntityHitboxDebugRendererMixin.java`, liquidbounce: `MixinEntityHitboxDebugRenderer.java`
- `EntityRenderDispatcher.class`: unknown-nova: `AccessorSkinChangeEntityRenderDispatcher.java`, unknown-nova: `MixinNoRenderEntityFire.java`, unknown-nova: `MixinShaderEspLevelRenderer.java`, donut: `EntityRenderDispatcherMixin.java`, meteor: `EntityRenderDispatcherMixin.java`, liquidbounce: `MixinEntityRenderDispatcher.java`
- `EntityRenderState.class`: meteor: `EntityRenderStateMixin.java`, liquidbounce: `MixinEntityRenderState.java`
- `EntityRenderer.class`: unknown-nova: `MixinNameProtectEntityRenderer.java`, meteor: `EntityRendererMixin.java`, liquidbounce: `MixinEntityRenderer.java`
- `FireworkRocketEntity.class`: meteor: `FireworkRocketEntityMixin.java`, liquidbounce: `MixinFireworkRocketEntity.java`
- `FirstPersonHandsAndItems.class`: meteor: `FirstPersonHandsAndItemsMixin.java`, liquidbounce: `MixinFirstPersonHandsAndItemsRenderer.java`
- `FirstPersonHandsAndItemsRenderer.class`: meteor: `FirstPersonHandsAndItemsRendererMixin.java`, liquidbounce: `MixinFirstPersonHandsAndItems.java`
- `FishingHook.class`: meteor: `FishingHookAccessor.java`, meteor: `FishingHookMixin.java`, liquidbounce: `MixinFishingHook.java`
- `FluidRenderer.class`: unknown-nova: `MixinLiquidBlockRenderer.java`, meteor: `FluidRendererMixin.java`
- `FogRenderer.class`: unknown-nova: `MixinAtmosphereFogRenderer.java`, meteor: `FogRendererMixin.java`, liquidbounce: `MixinFogRenderer.java`
- `Font.class`: unknown-nova: `MixinVanillaUiFont.java`, meteor: `FontMixin.java`, liquidbounce: `MixinFont.java`
- `FoodData.class`: meteor: `FoodDataMixin.java`, liquidbounce: `MixinFoodData.java`
- `FriendlyByteBuf.class`: meteor: `FriendlyByteBufMixin.java`, liquidbounce: `MixinFriendlyByteBuf.java`
- `GameRenderer.class`: unknown-nova: `AccessorGameRenderer.java`, unknown-nova: `MixinColorGradingGameRenderer.java`, unknown-nova: `MixinGameRendererEffects.java`, unknown-nova: `MixinHandAuraItemInHandRenderer.java`, unknown-nova: `MixinLevelRenderer.java`, unknown-nova: `MixinMotionBlurGameRenderer.java`, donut: `BaseFinderProjectionAccessor.java`, donut: `GameRendererMixin.java`, meteor: `GameRendererMixin.java`, liquidbounce: `MixinGameRenderer.java`
- `Gui.class`: unknown-nova: `MixinSpectreGui.java`, unknown-nova: `MixinVanillaUiGui.java`, donut: `HotbarMixin.java`, donut: `SidebarNameHiderMixin.java`, meteor: `GuiMixin.java`, liquidbounce: `MixinGui.java`
- `GuiGraphicsExtractor.class`: unknown-nova: `MixinVanillaUiGraphics.java`, meteor: `GuiGraphicsExtractorAccessor.java`, liquidbounce: `MixinGuiGraphicsExtractor.java`
- `GuiMessage.Line.class`: meteor: `GuiMessageVisibleMixin.java`, liquidbounce: `MixinGuiMessageLineVisible.java`
- `GuiMessage.class`: unknown-nova: `MixinNameProtectGuiMessage.java`, meteor: `GuiMessageMixin.java`, liquidbounce: `MixinGuiMessage.java`
- `GuiRenderer.class`: donut: `GuiRendererMixin.java`, meteor: `GuiRendererMixin.java`, liquidbounce: `MixinGuiRenderer.java`
- `Hud.class`: unknown-nova: `MixinCustomCrosshairGui.java`, unknown-nova: `MixinGui.java`, unknown-nova: `MixinNameProtectGui.java`, unknown-nova: `MixinNoInvLeakGui.java`, meteor: `HudMixin.java`, liquidbounce: `MixinHud.java`, liquidbounce: `MixinHudAccessor.java`
- `HumanoidArmorLayer.class`: meteor: `HumanoidArmorLayerMixin.java`, liquidbounce: `MixinHumanoidArmorLayer.java`
- `Item.class`: meteor: `ItemMixin.java`, liquidbounce: `MixinItem.java`
- `ItemCooldowns.class`: unknown-nova: `AccessorHudItemCooldowns.java`, liquidbounce: `MixinItemCooldowns.java`
- `ItemInHandRenderer.class`: unknown-nova: `MixinHandsItemInHandRenderer.java`, unknown-nova: `MixinSkinChangeItemInHandRenderer.java`, unknown-nova: `MixinSwingAnimationItemInHandRenderer.java`, donut: `HeldItemPrivacyMixin.java`
- `ItemStack.class`: meteor: `ItemStackMixin.java`, liquidbounce: `MixinItemStack.java`
- `JoinMultiplayerScreen.class`: unknown-nova: `AccessorMenusJoinMultiplayerScreen.java`, unknown-nova: `MixinMenusJoinMultiplayerScreen.java`, meteor: `JoinMultiplayerScreenMixin.java`
- `KeyMapping.class`: unknown-nova: `AccessorTriggerbotKeyMapping.java`, donut: `KeyMappingAccessor.java`, meteor: `KeyMappingAccessor.java`, liquidbounce: `MixinKeyMapping.java`
- `KeyboardHandler.class`: unknown-nova: `MixinKeyboardHandler.java`, donut: `BuilderKeyboardMixin.java`, meteor: `KeyboardHandlerMixin.java`, liquidbounce: `MixinKeyboardHandler.java`
- `KeyboardInput.class`: unknown-nova: `MixinMovementCorrectionKeyboardInput.java`, unknown-nova: `MixinSneakKeyboardInput.java`, unknown-nova: `MixinSpawnerProtectKeyboardInput.java`, meteor: `KeyboardInputMixin.java`, liquidbounce: `MixinKeyboardInput.java`
- `LavaFogEnvironment.class`: unknown-nova: `MixinNoRenderLavaFog.java`, liquidbounce: `MixinLavaFogEnvironment.java`
- `Level.class`: meteor: `LevelAccessor.java`, liquidbounce: `MixinLevel.java`, liquidbounce: `MixinLevelInvoker.java`
- `LevelExtractor.class`: unknown-nova: `MixinRenderExtraction.java`, meteor: `LevelExtractorMixin.java`
- `LevelLoadingScreen.class`: unknown-nova: `AccessorLevelLoadingScreen.java`, liquidbounce: `MixinLevelLoadingScreen.java`
- `LevelRenderer.class`: unknown-nova: `MixinBlockOverlayLevelRenderer.java`, unknown-nova: `MixinFreecamLevelRenderer.java`, unknown-nova: `MixinJumpCirclesLevelRenderer.java`, donut: `LevelRendererMixin.java`, meteor: `LevelRendererMixin.java`, liquidbounce: `MixinLevelRenderer.java`
- `Lightmap.class`: meteor: `LightmapMixin.java`, liquidbounce: `MixinLightmap.java`
- `LightmapRenderStateExtractor.class`: unknown-nova: `MixinLightTexture.java`, liquidbounce: `MixinLightmapRenderStateExtractor.java`
- `LivingEntity.class`: unknown-nova: `MixinElytraFlyLivingEntity.java`, unknown-nova: `MixinJesusLivingEntity.java`, unknown-nova: `MixinJumpCirclesLivingEntity.java`, unknown-nova: `MixinLivingEntity.java`, unknown-nova: `MixinNoJumpDelayLivingEntity.java`, unknown-nova: `MixinSprintLivingEntity.java`, unknown-nova: `MixinSwingAnimationLivingEntity.java`, meteor: `LivingEntityAccessor.java`, meteor: `LivingEntityMixin.java`, liquidbounce: `MixinLivingEntity.java`
- `LivingEntityRenderer.class`: unknown-nova: `MixinCharacterLivingEntityRenderer.java`, meteor: `LivingEntityRendererMixin.java`, liquidbounce: `MixinLivingEntityRenderer.java`
- `LoadingOverlay.class`: unknown-nova: `AccessorLoadingOverlay.java`, unknown-nova: `MixinLoadingOverlay.java`, liquidbounce: `MixinLoadingOverlay.java`, liquidbounce: `MixinLoadingOverlayAccessor.java`
- `LocalPlayer.class`: unknown-nova: `AccessorLocalPlayer.java`, unknown-nova: `MixinAirStuckLocalPlayer.java`, unknown-nova: `MixinEntityControlLocalPlayer.java`, unknown-nova: `MixinFlyLocalPlayer.java`, unknown-nova: `MixinLocalPlayer.java`, unknown-nova: `MixinSneakLocalPlayer.java`, unknown-nova: `MixinSpeedLocalPlayer.java`, unknown-nova: `MixinSprintLocalPlayer.java`, donut: `BuilderLocalPlayerAccessor.java`, meteor: `LocalPlayerAccessor.java`, meteor: `LocalPlayerMixin.java`, liquidbounce: `MixinLocalPlayer.java`
- `MapRenderer.class`: meteor: `MapRendererMixin.java`, liquidbounce: `MixinMapRenderer.java`
- `Minecraft.class`: unknown-nova: `AccessorAccountsMinecraft.java`, unknown-nova: `MixinGameRenderer.java`, unknown-nova: `MixinMinecraft.java`, unknown-nova: `MixinSpamMinecraft.java`, unknown-nova: `MixinSpawnerProtectMinecraft.java`, donut: `MinecraftMixin.java`, meteor: `MinecraftAccessor.java`, meteor: `MinecraftRenderFrameMixin.java`, liquidbounce: `MinecraftAccessor.java`, liquidbounce: `MixinMinecraft.java`
- `Mob.class`: unknown-nova: `MixinEntityControlMob.java`, meteor: `MobMixin.java`, liquidbounce: `MixinMob.java`
- `MobEffectFogEnvironment.class`: unknown-nova: `MixinMobEffectFogEnvironment.java`, meteor: `MobEffectFogEnvironmentMixin.java`, liquidbounce: `MixinMobEffectFogEnvironment.java`
- `ModelBlockRenderer.class`: unknown-nova: `MixinModelBlockRenderer.java`, meteor: `ModelBlockRendererMixin.java`, liquidbounce: `MixinModelBlockRenderer.java`
- `MouseHandler.class`: unknown-nova: `MixinMouseHandler.java`, unknown-nova: `MixinSpawnerProtectMouseHandler.java`, donut: `MouseHandlerMixin.java`, meteor: `MouseHandlerMixin.java`, liquidbounce: `MixinMouseHandler.java`, liquidbounce: `MixinMouseHandlerAccessor.java`
- `MultiPlayerGameMode.class`: unknown-nova: `AccessorBlockOverlayMultiPlayerGameMode.java`, unknown-nova: `AccessorElytraFlyMultiPlayerGameMode.java`, unknown-nova: `MixinFriendGuardMultiPlayerGameMode.java`, unknown-nova: `MixinMaceMultiPlayerGameMode.java`, unknown-nova: `MixinMultiPlayerGameMode.java`, unknown-nova: `MixinSpeedMineMultiPlayerGameMode.java`, donut: `SoundDetectorLocalMixin.java`, meteor: `MultiPlayerGameModeAccessor.java`, meteor: `MultiPlayerGameModeMixin.java`, liquidbounce: `MixinMultiPlayerGameMode.java`, liquidbounce: `MixinMultiPlayerGameModeAccessor.java`
- `MutableComponent.class`: meteor: `MutableComponentMixin.java`, liquidbounce: `MixinMutableComponent.java`
- `Options.class`: meteor: `OptionsMixin.java`, liquidbounce: `MixinOptions.java`
- `ParticleEngine.class`: meteor: `ParticleEngineMixin.java`, liquidbounce: `MixinParticleEngine.java`
- `Player.class`: unknown-nova: `MixinPlayer.java`, unknown-nova: `MixinSprintPlayer.java`, donut: `FlyPlayerSaveMixin.java`, meteor: `PlayerAccessor.java`, meteor: `PlayerMixin.java`, liquidbounce: `MixinPlayer.java`
- `PlayerInfo.class`: meteor: `PlayerInfoMixin.java`, liquidbounce: `MixinPlayerInfo.java`
- `PlayerTabOverlay.class`: unknown-nova: `MixinFakeStatsPlayerTabOverlay.java`, unknown-nova: `MixinNameProtectPlayerTabOverlay.java`, meteor: `PlayerTabOverlayMixin.java`, liquidbounce: `MixinPlayerTabOverlay.java`
- `PowderSnowBlock.class`: unknown-nova: `MixinJesusPowderSnowBlock.java`, meteor: `PowderSnowBlockMixin.java`, liquidbounce: `MixinPowderSnowBlock.java`
- `ProjectileUtil.class`: meteor: `ProjectileUtilMixin.java`, liquidbounce: `MixinProjectileUtil.java`
- `RenderType.class`: meteor: `RenderTypeAccessor.java`, liquidbounce: `MixinRenderTypeAccessor.java`
- `Scoreboard.class`: unknown-nova: `MixinFakeStatsScoreboard.java`, liquidbounce: `MixinScoreboard.java`
- `Screen.class`: unknown-nova: `MixinDuskBackdropScreen.java`, unknown-nova: `MixinVanillaUiScreen.java`, liquidbounce: `MixinScreen.java`
- `ScreenEffectRenderer.class`: unknown-nova: `MixinScreenEffectRenderer.java`, donut: `ScreenEffectRendererMixin.java`, meteor: `ScreenEffectRendererMixin.java`, liquidbounce: `MixinScreenEffectRenderer.java`
- `SectionCompiler.class`: unknown-nova: `MixinSectionCompiler.java`, liquidbounce: `MixinSectionCompiler.java`
- `ServerboundMovePlayerPacket.class`: unknown-nova: `AccessorJesusServerboundMovePlayerPacket.java`, unknown-nova: `AccessorServerboundMovePlayerPacket.java`, meteor: `ServerboundMovePlayerPacketAccessor.java`, meteor: `ServerboundMovePlayerPacketMixin.java`
- `SkyRenderer.class`: unknown-nova: `AccessorSkyRenderer.java`, unknown-nova: `MixinAtmosphereSkyRenderer.java`, meteor: `SkyRendererMixin.java`, liquidbounce: `MixinSkyRenderer.java`
- `SlimeBlock.class`: meteor: `SlimeBlockMixin.java`, liquidbounce: `MixinSlimeBlock.java`
- `Slot.class`: unknown-nova: `MixinNoInvLeakSlot.java`, meteor: `SlotMixin.java`
- `SpawnerRenderer.class`: meteor: `SpawnerRendererMixin.java`, liquidbounce: `MixinSpawnerRenderer.java`
- `StringUtil.class`: meteor: `StringUtilMixin.java`, liquidbounce: `MixinStringUtil.java`
- `TitleScreen.class`: meteor: `TitleScreenMixin.java`, liquidbounce: `MixinTitleScreen.java`
- `TridentItem.class`: unknown-nova: `MixinTridentBoostTridentItem.java`, unknown-nova: `MixinTridentItem.java`, meteor: `TridentItemMixin.java`, liquidbounce: `MixinTridentItem.java`
- `VisGraph.class`: unknown-nova: `MixinVisGraph.java`, meteor: `VisGraphMixin.java`, liquidbounce: `MixinVisGraph.java`
- `WeatherEffectRenderer.class`: unknown-nova: `MixinNoRenderWeather.java`, liquidbounce: `MixinWeatherEffectRenderer.java`
- `WebBlock.class`: meteor: `WebBlockMixin.java`, liquidbounce: `MixinWebBlock.java`
- `Window.class`: unknown-nova: `MixinBorderlessWindow.java`, unknown-nova: `MixinWindow.java`, liquidbounce: `MixinWindow.java`
