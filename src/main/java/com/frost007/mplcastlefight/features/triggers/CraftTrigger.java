package com.frost007.mplcastlefight.features.triggers;

import com.frost007.mplcastlefight.features.Trigger;
import org.bukkit.Material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class CraftTrigger extends Trigger {
    private final List<Material> items = new ArrayList<>();

    public CraftTrigger(Map<String, String> data){
        super(data);
        for (String s : data.get("items").split(" ")) {
            this.items.add(Material.valueOf(s));
        }
    }

    public boolean triggersThis(Material m){
        return items.contains(m);
    }

    @Override
    public void execute() {

    }
}
