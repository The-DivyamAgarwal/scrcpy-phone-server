#!/data/data/com.termux/files/usr/bin/bash
# PhoneMirror: Termux + real ws-scrcpy (NetrisTV) setup/start/stop.
# Serves the cast UI on port 8000, bound to the Tailscale interface
# (100.x) when present, otherwise all interfaces on the LAN.
set -u
MODE="${1:-start}"
HOME_DIR="$HOME"
WS_DIR="$HOME_DIR/ws-scrcpy"
PORT=8000

tailscale_ip() {
  ip -4 addr show 2>/dev/null | awk '/inet 100\./{sub(/\/.*/,"",$2); print $2; exit}'
}

if [ "$MODE" = "stop" ]; then
  # Match only the node server. A broad "ws-scrcpy" pattern also
  # matches this script's own command line (setup-ws-scrcpy.sh stop)
  # and kills the script before it can stop anything. The [n]
  # bracket keeps the pattern from matching itself, too.
  pkill -f "[n]ode.*dist/index" 2>/dev/null || true
  echo "ws-scrcpy stopped."
  exit 0
fi

echo "== PhoneMirror ws-scrcpy setup =="
# 1. Packages (first run only; cached afterwards)
if ! command -v node >/dev/null 2>&1 || ! command -v adb >/dev/null 2>&1; then
  pkg update -y
  pkg install -y nodejs git android-tools
fi

# 2. ws-scrcpy source (NetrisTV), build once
if [ ! -d "$WS_DIR/.git" ]; then
  git clone --depth 1 https://github.com/NetrisTV/ws-scrcpy.git "$WS_DIR"
fi
cd "$WS_DIR" || exit 1
if [ ! -d node_modules ] || [ ! -d dist ]; then
  npm install
  npm run build || npm run dist || true
fi

# 3. adb self-connection over wireless debugging.
#    Pair once manually if needed:
#      Developer options -> Wireless debugging -> Pair device with pairing code
#      adb pair 127.0.0.1:<pairing-port> <code>
#    Then connect to the wireless-debugging port shown on that screen.
if ! adb devices | grep -qw device; then
  echo "No adb device yet. Trying mDNS wireless debugging discovery..."
  adb mdns services || true
  echo "If nothing connects: open Developer options -> Wireless debugging,"
  echo "pair once with:  adb pair 127.0.0.1:<pairing-port> <code>"
  echo "then connect:    adb connect 127.0.0.1:<debugging-port>"
  echo "and run Start again."
fi
adb devices

# 4. Start ws-scrcpy on the Tailscale interface, port 8000.
IP="$(tailscale_ip)"
HOST="${IP:-0.0.0.0}"
echo "Starting ws-scrcpy on http://$HOST:$PORT/"
echo "Open that URL in a browser on your tailnet to cast + control."
export PORT="$PORT"
export HOST="$HOST"
if [ -f dist/index.js ]; then
  exec node dist/index.js
else
  exec npm start
fi
