package com.frost007.mplcastlefight.utils;

import org.bukkit.ChatColor;

public class ColorUtils {
    public static String replaceChatColorSymbol(String text) {
        return text.replace("&", String.valueOf(ChatColor.COLOR_CHAR));
    }

    public static ChatColor getChatColorFromString(String stringColor) {
        String replaced = stringColor.replace("&", "");
        return ChatColor.getByChar(replaced);
    }
}
