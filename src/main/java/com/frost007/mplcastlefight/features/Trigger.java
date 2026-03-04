package com.frost007.mplcastlefight.features;

import java.util.Map;
public abstract class Trigger {
    private final int forceActivateAt;

    public Trigger(Map<String, String> data) {
        this.forceActivateAt = data.containsKey("force-activate-at") ? Integer.parseInt(data.get("force-activate-at")) : -1;
    }

    public abstract void execute();

    public int getForceActivateAt() {
        return forceActivateAt;
    }
}
