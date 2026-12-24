package com.marrybye.skinrestorerretro.client;

import com.marrybye.mbui.client.MbUiFactory;
import com.marrybye.skinrestorerretro.SkinRestorerRetro;

public class SkinGuiFactory extends MbUiFactory {

    public SkinGuiFactory() {
        super(SkinRestorerRetro.MODID, SkinConfigScreen.class);
    }
}
