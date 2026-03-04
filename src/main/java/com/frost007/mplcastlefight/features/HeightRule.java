package com.frost007.mplcastlefight.features;

import org.bukkit.potion.PotionEffect;

import java.util.List;

public record HeightRule(int height, List<PotionEffect> effects) {}