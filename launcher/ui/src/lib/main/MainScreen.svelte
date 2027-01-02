<!-- lib/main/MainScreen.svelte -->
<script>
    import {invoke} from "@nova/core";
    import {listen} from "@nova/event";
    import {confirm} from "@nova/dialog";
    import VerticalFlexWrapper from "../common/VerticalFlexWrapper.svelte";
    import MainHeader from "./MainHeader.svelte";
    import ContentWrapper from "./ContentWrapper.svelte";
    import LaunchArea from "./LaunchArea.svelte";
    import NewsArea from "./news/NewsArea.svelte";
    import VersionWarning from "./VersionWarning.svelte";
    import ClientLog from "./log/ClientLog.svelte";
    import Settings from "./settings/Settings.svelte";
    import FirstRunWarning from "./FirstRunWarning.svelte";
    import {onMount} from "svelte";
    import {_, date, locale} from "svelte-i18n";
    import {english, languages} from "../../i18n.js";

    export let client;
    export let options;
    export let error;

    let clientAccount = null;

    let instances = [];
    let instance = null;
    let launching = false;
    $: starting = launching || instances.some(listed => listed.state === "starting");

    let logs = {};
    let logShown = null;
    let settingsShown = false;
    let settingsTab = "General";
    let launchVersionWarningShown = false;
    let firstRunWarningShown = false;
    let launchVersionWarningCountdown = 0;

    let versionState = {
        currentBuild: null,
        recommendedMods: [],
        customMods: []
    };

    let progressState = {
        max: 0,
        value: 0,
        label: null,
        speed: 0
    };

    $: if (launchVersionWarningShown && launchVersionWarningCountdown > 0) {
        const countdown = setInterval(() => {
            launchVersionWarningCountdown--;
            if (launchVersionWarningCountdown <= 0) clearInterval(countdown);
        }, 1000);
    }

    function updateModStates() {
        const branchName = "nextgen"; // todo: remove this later
        if (!options.version.options[branchName]) {
            options.version.options[branchName] = {
                modStates: {},
                customModStates: {}
            };
        }

        const branchOptions = options.version.options[branchName];
        versionState.recommendedMods.forEach(mod => {
            branchOptions.modStates[mod.name] = mod.enabled;
        });
        versionState.customMods.forEach(mod => {
            branchOptions.customModStates[mod.name] = mod.enabled;
        });
        options.store();
    }

    let buildRequest = 0;
    let buildLoading = true;

    async function updateData() {
        const current = ++buildRequest;
        buildLoading = true;
        // An older custom-mod request must not repopulate a different/absent build.
        ++modsRequest;
        try {
            const build = await invoke("request_build", { client, options });
            if (current !== buildRequest) return;

            if (!build) {
                // An absent offline installation is a completed check, not loading.
                const changed = options.version.buildId !== -1;
                options.version.buildId = -1;
                versionState.currentBuild = null;
                versionState.recommendedMods = [];
                versionState.customMods = [];
                if (changed) await options.store();
                return;
            }

            const changelog = await invoke("fetch_changelog", {
                client,
                buildId: build.buildId
            });
            if (current !== buildRequest) return;

            versionState.currentBuild = {
                ...build,
                changelog: changelog.changelog
            };
            await updateMods();
        } catch (e) {
            if (current !== buildRequest) return;
            console.error("Failed to load the build:", e);
            error = {
                message: $_("errors.api"),
                error: e
            };
        } finally {
            if (current === buildRequest) buildLoading = false;
        }
    }

    // The Client tab asks Modrinth about the custom mods once they are read from disk.
    $: clientTabShown = settingsShown && settingsTab === "Client";
    $: if (clientTabShown) updateMods();

    let modsRequest = 0;

    async function updateMods() {
        const build = versionState.currentBuild;
        if (!build) return;

        const current = ++modsRequest;
        const customMods = check => invoke("get_custom_mods", {
            options,
            branch: build.branch,
            mcVersion: build.mcVersion,
            subsystem: build.subsystem,
            check
        });

        const [newRecommendedMods, newCustomMods] = await Promise.all([
            invoke("request_mods", {
                client,
                mcVersion: build.mcVersion,
                subsystem: build.subsystem
            }),
            customMods(false)
        ]);
        if (current !== modsRequest) return;

        const branchOptions = options.version.options[build.branch];

        if (branchOptions) {
            newRecommendedMods.forEach(mod => {
                mod.enabled = branchOptions.modStates[mod.name] ?? mod.enabled;
            });
        }

        versionState.recommendedMods = newRecommendedMods;
        versionState.customMods = newCustomMods;

        if (clientTabShown) {
            const checkedCustomMods = await customMods(true);
            if (current === modsRequest) versionState.customMods = checkedCustomMods;
        }
    }

    async function runClientWithWarning() {
        if (buildLoading || !versionState.currentBuild || starting) return;
        const isWarning = options.version.buildId !== -1;

        if (isWarning) {
            launchVersionWarningShown = true;
            launchVersionWarningCountdown = 3;
        } else {
            await runClient();
        }
    }

    const WARNING_MEMORY = 4096;

    async function runClient() {
        if (buildLoading || !versionState.currentBuild || starting) return;
        if (options.launcher.firstRun) {
            firstRunWarningShown = true;
            return;
        }

        try {
            launching = true;
            progressState = { max: 0, value: 0, label: { key: "startingClient" }, speed: 0 };

            await authenticate();
            await checkMemory();
            const id = await launchClient();
            await refreshInstances();
            instance = instances.find(listed => listed.id === id) ?? null;
        } catch (error) {
            console.error("Failed to start client:", error);
            logs[0] = [{ kind: "launcher", level: "ERROR", text: $_("main.startFailed", { values: { error: `${error}` } }) }];
            logShown = 0;
        } finally {
            launching = false;
        }
    }

    async function refreshInstances() {
        instances = await invoke("list_instances");
        instance = instances.find(listed => listed.id === instance?.id) ?? null;
    }

    async function updateClientAccount() {
        try {
            clientAccount = await invoke("client_account", {client, options});
        } catch (e) {
            console.error("Failed to load client account:", e);
        }
    }

    async function authenticate() {
        progressState.label = { key: "refreshingSession" };
        try {
            options.start.account = await invoke("refresh", {
                client,
                accountData: options.start.account
            });
        } catch (e) {
            options.start.account = null;
            throw e;
        }
    }

    async function checkMemory() {
        if (options.start.memory < WARNING_MEMORY) {
            const confirmed = await confirm(
                $_("main.lowMemory", { values: { memory: WARNING_MEMORY } })
            );

            if (!confirmed) {
                throw new Error("Memory warning declined");
            }
        }
    }

    async function launchClient() {
        await options.store();
        return invoke("run_client", {
            client,
            buildId: versionState.currentBuild.buildId,
            options,
            mods: [...versionState.recommendedMods, ...versionState.customMods],
            language: ($languages.find(language => language.code === $locale) ?? english).minecraft
        });
    }

    async function terminateClient() {
        await invoke("terminate", { id: instance.id });
    }

    function hideLog() {
        if (!instances.some(listed => listed.id === logShown)) delete logs[logShown];
        logShown = null;
    }

    function showSettings(tab) {
        settingsTab = tab;
        settingsShown = true;
    }

    async function continueAfterFirstRun() {
        await hideFirstRunWarning();
        await runClient();
    }

    async function hideFirstRunWarning() {
        firstRunWarningShown = false;
        if (options.launcher.firstRun) {
            options.launcher.firstRun = false;
            await options.store();
        }
    }

    async function switchToLatest() {
        launchVersionWarningShown = false;
        options.version.buildId = -1;
        await options.store();
        await updateData();
        await runClient();
    }

    let logFlushScheduled = false;
    function scheduleLogFlush() {
        if (logFlushScheduled) return;
        logFlushScheduled = true;
        requestAnimationFrame(() => {
            logFlushScheduled = false;
            logs = logs;
        });
    }

    listen("process-output", (event) => {
        const { id, line } = event.payload;
        (logs[id] ??= []).push(line);
        if (logs[id].length > 500) logs[id].splice(0,logs[id].length - 500);
        scheduleLogFlush();
    });

    listen("progress-update", (event) => {
        const { type, value } = event.payload;
        switch (type) {
            case "max":
                progressState.max = value;
                break;
            case "progress":
                progressState.value = value;
                break;
            case "label":
                progressState.label = value;
                break;
            case "speed":
                progressState.speed = value;
                break;
        }
    });

    listen("client-running", refreshInstances);

    listen("client-exited", (event) => {
        const { id } = event.payload;
        if (logShown !== id) delete logs[id];
        refreshInstances();
        updateClientAccount();
    });

    listen("client-error", (event) => {
        logShown = event.payload.id;
    });

    onMount(async () => {
        updateClientAccount();
        refreshInstances();
        await updateData();
    });
</script>

{#if firstRunWarningShown}
    <FirstRunWarning
            on:hide={hideFirstRunWarning}
            on:continue={continueAfterFirstRun}
    />
{/if}

{#if launchVersionWarningShown}
    <VersionWarning
            {launchVersionWarningCountdown}
            on:switchToLatest={switchToLatest}
            on:runClientAnyway={async () => {
                launchVersionWarningShown = false;
                await runClient();
            }}
            on:hide={() => launchVersionWarningShown = false}
    />
{/if}

{#if logShown !== null}
    <ClientLog messages={logs[logShown] ?? []} on:hideClientLog={hideLog} />
{/if}

{#if settingsShown}
    <Settings
            {client}
            bind:options
            bind:clientAccount
            bind:activeTab={settingsTab}
            {versionState}
            on:updateData={updateData}
            on:updateModStates={updateModStates}
            on:updateMods={updateMods}
            on:hide={async () => {
                settingsShown = false;
                await options.store();
                // The data location may have changed, which has its own custom mods
                await updateMods();
            }}
    />
{/if}

<VerticalFlexWrapper
        blur={settingsShown || logShown !== null || launchVersionWarningShown || firstRunWarningShown}
>
    <MainHeader
            account={options.start.account}
            running={starting}
            {progressState}
            on:showSettings={() => showSettings("General")}
    />

    <ContentWrapper>
        <LaunchArea
                loading={buildLoading}
                unavailable={!buildLoading && !versionState.currentBuild}
                versionInfo={{
                    bannerUrl: "nova.png",
                    title: buildLoading ? $_("common.loading") : versionState.currentBuild ?
                        `Unknown Nova v${versionState.currentBuild.lbVersion}` : $_("main.noClient"),
                    date: !buildLoading && versionState.currentBuild?.date ?
                        $date(new Date(versionState.currentBuild.date), { year: "numeric", month: "numeric", day: "numeric" }) : "",
                    description: buildLoading ? $_("common.loading") : versionState.currentBuild ?
                        versionState.currentBuild.changelog : $_("main.noClientDescription")
                }}
                mcVersion={versionState.currentBuild?.mcVersion}
                lbVersion={versionState.currentBuild?.lbVersion}
                canLaunch={!buildLoading && !!versionState.currentBuild && !starting}
                on:refresh={updateData}
                {instances}
                bind:instance
                on:showVersionSelect={() => showSettings("Client")}
                on:showClientLog={() => logShown = instance?.id ?? 0}
                on:launch={runClientWithWarning}
                on:terminate={terminateClient}
        />
        <NewsArea {client} />
    </ContentWrapper>
</VerticalFlexWrapper>
