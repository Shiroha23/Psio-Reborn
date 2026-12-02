#!/usr/bin/env bash
# Multiplayer test: starts a dedicated server (runMpServer) and a client (runMpClient) that joins it and checks
# Psi regeneration, cell charge sync, server-config sync, an in-world charger's sync and a Draw Energy flare.
# Results: run-mp-client/psio_mp_results.txt. Exit code 0 only if every check passed and no Psio/Psi errors were logged.
#
# Writing eula.txt below means accepting the Minecraft EULA (https://aka.ms/MinecraftEULA) for this test server.
set -u
cd "$(dirname "$0")/.."
SERVER=run-mp-server
CLIENT=run-mp-client
mkdir -p "$SERVER/defaultconfigs" "$CLIENT"
rm -rf "$SERVER/world" "$CLIENT/psio_mp_results.txt"
# a fresh client shows the accessibility onboarding screen first, which blocks --quickPlayMultiplayer
if [ ! -f "$CLIENT/options.txt" ]; then
    echo "onboardAccessibility:false" > "$CLIENT/options.txt"
    echo "pauseOnLostFocus:false" >> "$CLIENT/options.txt"
fi

echo "eula=true" > "$SERVER/eula.txt"
cat > "$SERVER/server.properties" <<'PROPS'
server-port=25599
online-mode=false
enforce-secure-profile=false
spawn-protection=0
level-type=minecraft\:flat
gamemode=survival
difficulty=peaceful
spawn-monsters=false
motd=Psio multiplayer test
PROPS
# a non-default server config value: the client must receive it (config sync check)
cat > "$SERVER/defaultconfigs/psio-server.toml" <<'TOML'
[psiCells]
	tier1Capacity = 12345
TOML

./gradlew runMpServer --console=plain > "$SERVER/test-server.log" 2>&1 &
SERVER_PID=$!
echo "waiting for the server..."
for _ in $(seq 1 240); do
    grep -q 'Done (' "$SERVER/test-server.log" 2>/dev/null && break
    if ! kill -0 "$SERVER_PID" 2>/dev/null; then echo "server exited early"; tail -20 "$SERVER/test-server.log"; exit 1; fi
    sleep 1
done
grep -q 'Done (' "$SERVER/test-server.log" || { echo "server did not start"; exit 1; }

echo "server up, starting client..."
timeout 600 ./gradlew runMpClient --console=plain > "$CLIENT/test-client.log" 2>&1
# the client sends /psiomp stop when it finishes; give the server time to shut down
for _ in $(seq 1 60); do kill -0 "$SERVER_PID" 2>/dev/null || break; sleep 1; done
kill "$SERVER_PID" 2>/dev/null

echo "---- results ----"
cat "$CLIENT/psio_mp_results.txt" 2>/dev/null || echo "no results file (client did not finish)"
echo "---- errors mentioning psio/psi ----"
# match Psio/Psi code, log tags and resource ids, not file paths (the checkout itself is called Psio-Reborn)
ERRORS=$(grep -h -E '(ERROR|FATAL|Exception)' "$SERVER/test-server.log" "$CLIENT/test-client.log" \
    | grep -E 'io\.github\.shiroha23|vazkii\.psi|\[io\.gi\.sh\.ps\.|\[ps\.ps\.|psio:|psi:' \
    | grep -v 'Registered loaders:' || true)  # other mods' missing-loader errors list every loader, ours included
echo "${ERRORS:-none}"
grep -q '^RESULT PASS' "$CLIENT/psio_mp_results.txt" 2>/dev/null && [ -z "$ERRORS" ]
