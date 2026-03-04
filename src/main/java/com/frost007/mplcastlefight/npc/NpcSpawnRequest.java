package com.frost007.mplcastlefight.npc;

import org.bukkit.Location;

public record NpcSpawnRequest(String id, Location location, boolean isHuman) {
}
