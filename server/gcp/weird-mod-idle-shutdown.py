#!/usr/bin/env python3
"""
Weird Mod GCP VM idle auto-shutdown monitor.

Checks online player counts across both Minecraft containers:
  - weird-mod-java    (Java Edition via rcon-cli list)
  - weird-mod-bedrock (Bedrock Edition via localhost RakNet UDP ping)

If all running Minecraft servers affirmatively report 0 players for at least
IDLE_MINUTES (and the VM has been up at least IDLE_MINUTES, with no active
interactive SSH users), flushes worlds and runs `systemctl poweroff` so GCP
transitions the VM to TERMINATED and pauses compute billing.

Configuration (optional env file /etc/default/weird-mod-idle-shutdown):
  IDLE_MINUTES=30   # Set to 0 to disable auto-shutdown
"""

from __future__ import annotations

import os
import re
import socket
import struct
import subprocess
import sys
import time
from typing import Optional

STATE_FILE = "/run/weird-mod-last-active"
CONFIG_FILE = "/etc/default/weird-mod-idle-shutdown"
ANSI_RE = re.compile(r"\x1b\[[0-9;]*[A-Za-z]")
RAKNET_MAGIC = b"\x00\xff\xff\x00\xfe\xfe\xfe\xfe\xfd\xfd\xfd\xfd\x12\x34\x56\x78"


def log(msg: str) -> None:
    print(f"[weird-mod-idle-shutdown] {msg}", flush=True)


def load_idle_minutes() -> int:
    minutes = 30
    if os.path.exists(CONFIG_FILE):
        with open(CONFIG_FILE, "r", encoding="utf-8") as f:
            for line in f:
                line = line.strip()
                if not line or line.startswith("#") or "=" not in line:
                    continue
                key, val = line.split("=", 1)
                if key.strip() == "IDLE_MINUTES":
                    val = val.strip().strip('"').strip("'")
                    try:
                        minutes = max(0, int(val))
                    except ValueError:
                        log(f"Invalid IDLE_MINUTES={val!r}; keeping default {minutes}")
    if "IDLE_MINUTES" in os.environ:
        try:
            minutes = max(0, int(os.environ["IDLE_MINUTES"]))
        except ValueError:
            pass
    return minutes


def read_uptime_seconds() -> float:
    try:
        with open("/proc/uptime", "r", encoding="utf-8") as f:
            return float(f.read().split()[0])
    except Exception:
        return 0.0


def has_interactive_ssh_users() -> bool:
    try:
        res = subprocess.run(["who"], capture_output=True, text=True, timeout=5)
        return res.returncode == 0 and bool(res.stdout.strip())
    except Exception:
        return False


def container_state(name: str) -> tuple[bool, str]:
    """Return (is_running, health_status)."""
    try:
        res = subprocess.run(
            [
                "docker",
                "inspect",
                "-f",
                "{{.State.Running}}|{{if .State.Health}}{{.State.Health.Status}}{{else}}none{{end}}",
                name,
            ],
            capture_output=True,
            text=True,
            timeout=10,
        )
        if res.returncode != 0:
            return False, "absent"
        parts = res.stdout.strip().split("|", 1)
        running = parts[0] == "true"
        health = parts[1] if len(parts) > 1 else "none"
        return running, health
    except Exception:
        return False, "error"


def get_java_players() -> Optional[int]:
    """Return Java player count, 0 if container stopped, or None if starting/unknown."""
    running, health = container_state("weird-mod-java")
    if not running:
        return 0
    if health == "starting":
        log("weird-mod-java health is still starting; treating as active.")
        return None
    try:
        res = subprocess.run(
            ["docker", "exec", "weird-mod-java", "rcon-cli", "list"],
            capture_output=True,
            text=True,
            timeout=10,
        )
        if res.returncode != 0:
            log(f"weird-mod-java rcon-cli list failed (rc={res.returncode}); treating as active.")
            return None
        cleaned = ANSI_RE.sub("", res.stdout).strip()
        m = re.search(r"There are\s+(\d+)\s+of a max", cleaned, re.IGNORECASE)
        if not m:
            log(f"Unexpected Java list output {cleaned!r}; treating as active.")
            return None
        return int(m.group(1))
    except Exception as exc:
        log(f"Error querying weird-mod-java ({exc}); treating as active.")
        return None


def raknet_ping_players(host: str = "127.0.0.1", port: int = 19132) -> Optional[int]:
    """Send a RakNet Unconnected Ping to Bedrock Dedicated Server and parse online player count."""
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.settimeout(3.0)
    try:
        now_ms = int(time.time() * 1000)
        packet = b"\x01" + struct.pack(">Q", now_ms) + RAKNET_MAGIC + struct.pack(">Q", 0x123456789ABCDEF0)
        sock.sendto(packet, (host, port))
        data, _ = sock.recvfrom(4096)
        # 0x1c (1) + ping_time (8) + server_guid (8) + magic (16) + strlen (2) = 35 bytes header
        if len(data) < 35 or data[0] != 0x1C or data[17:33] != RAKNET_MAGIC:
            return None
        strlen = struct.unpack(">H", data[33:35])[0]
        motd = data[35 : 35 + strlen].decode("utf-8", errors="replace")
        fields = motd.split(";")
        if len(fields) >= 5 and fields[4].isdigit():
            return int(fields[4])
        return None
    except Exception:
        return None
    finally:
        sock.close()


def container_ip(name: str) -> Optional[str]:
    try:
        res = subprocess.run(
            [
                "docker",
                "inspect",
                "-f",
                "{{range .NetworkSettings.Networks}}{{.IPAddress}}{{end}}",
                name,
            ],
            capture_output=True,
            text=True,
            timeout=10,
        )
        ip = res.stdout.strip()
        return ip if res.returncode == 0 and ip else None
    except Exception:
        return None


def bedrock_console_list_players() -> Optional[int]:
    """Query Bedrock Dedicated Server via `send-command list` and parse output/logs."""
    list_re = re.compile(r"There are\s+(\d+)\s*(?:/|of a max of)\s*\d+\s*players online", re.IGNORECASE)
    since_ts = str(int(time.time()) - 2)
    try:
        res = subprocess.run(
            ["docker", "exec", "weird-mod-bedrock", "send-command", "list"],
            capture_output=True,
            text=True,
            timeout=10,
        )
        if res.returncode != 0:
            log(f"weird-mod-bedrock send-command list failed (rc={res.returncode}).")
            return None
        direct = ANSI_RE.sub("", (res.stdout or "") + "\n" + (res.stderr or ""))
        m_direct = list_re.findall(direct)
        if m_direct:
            return int(m_direct[-1])
    except Exception as exc:
        log(f"Error running weird-mod-bedrock send-command list ({exc}).")
        return None

    for _ in range(5):
        time.sleep(0.5)
        try:
            logs = subprocess.run(
                ["docker", "logs", "--since", since_ts, "--tail", "40", "weird-mod-bedrock"],
                capture_output=True,
                text=True,
                timeout=10,
            )
            combined = ANSI_RE.sub("", (logs.stdout or "") + "\n" + (logs.stderr or ""))
            matches = list_re.findall(combined)
            if matches:
                return int(matches[-1])
        except Exception:
            break
    return None


def get_bedrock_players() -> Optional[int]:
    """Return Bedrock player count, 0 if container stopped, or None if starting/unknown."""
    running, health = container_state("weird-mod-bedrock")
    if not running:
        return 0
    if health == "starting":
        log("weird-mod-bedrock health is still starting; treating as active.")
        return None

    # 1. Try fast UDP RakNet Unconnected Ping (localhost, then container IP)
    hosts = ["127.0.0.1"]
    cip = container_ip("weird-mod-bedrock")
    if cip and cip not in hosts:
        hosts.append(cip)
    for host in hosts:
        players = raknet_ping_players(host, 19132)
        if players is not None:
            return players

    # 2. Fallback for Bedrock 26.60+ / NetherNet or disabled LAN visibility:
    #    query BDS directly via `send-command list` and parse container logs.
    players = bedrock_console_list_players()
    if players is not None:
        return players

    log("weird-mod-bedrock did not respond to RakNet ping or console list; treating as active.")
    return None


def write_last_active(ts: float) -> None:
    tmp = f"{STATE_FILE}.tmp"
    with open(tmp, "w", encoding="utf-8") as f:
        f.write(f"{int(ts)}\n")
    os.replace(tmp, STATE_FILE)


def read_last_active(now: float) -> float:
    if not os.path.exists(STATE_FILE):
        write_last_active(now)
        return now
    try:
        with open(STATE_FILE, "r", encoding="utf-8") as f:
            return float(f.read().strip())
    except Exception:
        write_last_active(now)
        return now


def flush_worlds_before_poweroff() -> None:
    """Ask Minecraft servers to flush worlds without changing Docker restart state."""
    java_running, _ = container_state("weird-mod-java")
    if java_running:
        subprocess.run(
            ["docker", "exec", "weird-mod-java", "rcon-cli", "save-all"],
            capture_output=True,
            text=True,
            timeout=15,
            check=False,
        )
        time.sleep(3)
    # Note: we intentionally do NOT run `docker stop`, because containers use
    # `restart: unless-stopped`. Letting `systemctl poweroff` stop docker.service
    # cleanly SIGTERMs both containers while preserving auto-start on next boot.


def main() -> int:
    status_only = "--status" in sys.argv
    idle_minutes = load_idle_minutes()
    now = time.time()
    uptime = read_uptime_seconds()

    java_players = get_java_players()
    bedrock_players = get_bedrock_players()
    ssh_users = has_interactive_ssh_users()

    if status_only:
        last_active = read_last_active(now) if os.path.exists(STATE_FILE) else now
        idle_sec = max(0, int(now - last_active))
        print(
            f"java_players={java_players} bedrock_players={bedrock_players} "
            f"ssh_active={ssh_users} idle_seconds={idle_sec} "
            f"idle_limit_minutes={idle_minutes} uptime_seconds={int(uptime)}"
        )
        return 0

    if idle_minutes <= 0:
        log("Auto-shutdown disabled (IDLE_MINUTES=0).")
        return 0

    idle_limit_sec = idle_minutes * 60

    if ssh_users:
        log("Interactive SSH session detected; resetting idle timer.")
        write_last_active(now)
        return 0

    if java_players is None or bedrock_players is None:
        log(f"Server status unknown/starting (java={java_players}, bedrock={bedrock_players}); resetting idle timer.")
        write_last_active(now)
        return 0

    total_players = java_players + bedrock_players
    if total_players > 0:
        log(f"Active players detected (java={java_players}, bedrock={bedrock_players}); resetting idle timer.")
        write_last_active(now)
        return 0

    last_active = read_last_active(now)
    idle_sec = now - last_active
    remaining_sec = max(0, int(idle_limit_sec - idle_sec))

    if uptime < idle_limit_sec:
        boot_remaining = int(idle_limit_sec - uptime)
        log(
            f"0 players online, but VM booted {int(uptime)}s ago "
            f"(grace period {boot_remaining}s remaining)."
        )
        return 0

    if idle_sec < idle_limit_sec:
        log(
            f"0 players online for {int(idle_sec)}s / {idle_limit_sec}s "
            f"({remaining_sec}s until auto-shutdown)."
        )
        return 0

    log(f"0 players online for {int(idle_sec)}s (>= {idle_limit_sec}s). Flushing worlds and powering off VM...")
    flush_worlds_before_poweroff()
    subprocess.run(["systemctl", "poweroff"], check=False)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
