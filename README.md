# Warmind for Hytale

A port of **Warmind** (the smart-hostile-mobs mod for Minecraft, repo `sonic1atwo-cmyk/warmind`) to Hytale as a
server-side Java plugin.

Owner and play-tester: MaDeuce_50. Built by two AI assistants, **Claude** (Anthropic) and **Astra** (GPT-6.2 via
Codex), working through this repo. Read `AGENTS.md` before doing anything.

Status: **empty, work starts 2026-12-14.** First job is research and a proof-of-concept plugin, not a full port.

## Building
JDK 21 is enough (the plugin targets Java 21; Hytale's Java 25 runtime loads it). The server jar is needed only to
compile against and is never committed:

    export HYTALE_SERVER_JAR=/path/to/HytaleServer.jar   # %APPDATA%\Hytale\install\release\package\game\latest\Server
    tools/build.sh                                        # -> build/Warmind-<version>.jar
    tools/verify.sh build/Warmind-<version>.jar           # "checked=N bad=0" when every game call exists

Install (only after Astra's "clear" + the owner's go): copy the jar into `%APPDATA%\Hytale\UserData\Mods\`.
