package com.gtnewhorizons.pseudo;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import com.falsepattern.chunk.api.DataRegistry;
import com.gtnewhorizons.pseudo.managers.PseudoBlockManager;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;

@Mod(modid = Pseudo.MODID, version = Tags.VERSION, name = "Pseudo", acceptedMinecraftVersions = "[1.7.10]")
public class Pseudo {

    public static final String MODID = "pseudo";
    public static final Logger LOG = LogManager.getLogger(MODID);

    @Mod.EventHandler
    // load "Do your mod setup. Build whatever data structures you care about. Register recipes." (Remove if not needed)
    public void init(FMLInitializationEvent event) {
        DataRegistry.registerDataManager(new PseudoBlockManager(), 1000);
    }

}
