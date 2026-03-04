package com.frost007.mplcastlefight.features.triggers;


import com.frost007.mplcastlefight.features.Trigger;

import java.util.Map;

public class NoTrigger extends Trigger {
    public NoTrigger(Map<String, String> data) {
        super(data);
    }

    @Override
    public void execute() {

    }
}
