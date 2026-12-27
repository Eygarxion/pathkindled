package com.pathkindled;

import com.mojang.logging.LogUtils;
import com.pathkindled.assassin.Assassin;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.ClassSelection;
import com.pathkindled.classes.Archer;
import com.pathkindled.classes.Barbarian;
import com.pathkindled.classes.Healer;
import com.pathkindled.classes.Mage;
import com.pathkindled.classes.Summoner;
import com.pathkindled.classes.Warrior;
import com.pathkindled.combat.Afflictions;
import com.pathkindled.combat.Barriers;
import com.pathkindled.combat.BoltSeries;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.CombatEvents;
import com.pathkindled.combat.Controls;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.PathkindledAttributes;
import com.pathkindled.combat.PathkindledEntities;
import com.pathkindled.combat.Powers;
import com.pathkindled.combat.Ranged;
import com.pathkindled.combat.Shields;
import com.pathkindled.combat.UltimateArts;
import com.pathkindled.combat.WeaponAbilities;
import com.pathkindled.combat.WeaponEvents;
import com.pathkindled.combat.Zones;
import com.pathkindled.config.Balance;
import com.pathkindled.debug.DebugCommands;
import com.pathkindled.item.Brand;
import com.pathkindled.item.Brands;
import com.pathkindled.item.ClassLoot;
import com.pathkindled.item.KingsCrown;
import com.pathkindled.item.PathkindledItems;
import com.pathkindled.item.RelicPowers;
import com.pathkindled.item.SetBonuses;
import com.pathkindled.kit.Burdens;
import com.pathkindled.kit.Dots;
import com.pathkindled.kit.KitEvents;
import com.pathkindled.network.PathkindledNetwork;
import com.pathkindled.progression.ExperienceCommand;
import com.pathkindled.progression.Progression;
import com.pathkindled.progression.Shares;
import com.pathkindled.race.Eating;
import com.pathkindled.race.GoldInChests;
import com.pathkindled.race.RacePowers;
import com.pathkindled.race.RaceTraits;
import com.pathkindled.race.Races;
import com.pathkindled.resource.Resources;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.PufferfishBridge;
import com.pathkindled.skill.Skills;
import com.pathkindled.start.Deeds;
import com.pathkindled.start.FirstSteps;
import com.pathkindled.summon.Summons;
import com.pathkindled.ultimate.UltimateBond;
import com.pathkindled.ultimate.UltimateData;
import com.pathkindled.ultimate.UltimateWeapons;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(Pathkindled.MOD_ID)
public final class Pathkindled {
    public static final String MOD_ID = "pathkindled";

    private static final Logger LOGGER = LogUtils.getLogger();

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    public Pathkindled(IEventBus modBus, ModContainer container) {
        CharacterAttachments.register(modBus);
        UltimateData.register(modBus);
        Brand.register(modBus);
        ClassLoot.register(modBus);
        Deeds.register(modBus);
        PathkindledItems.register(modBus);
        PathkindledEntities.register(modBus);
        PathkindledAttributes.register(modBus);
        GoldInChests.register(modBus);
        modBus.addListener(PathkindledNetwork::register);
        modBus.addListener(StoryLink::send);
        modBus.addListener(StoryLink::receive);
        NeoForge.EVENT_BUS.register(Races.class);
        NeoForge.EVENT_BUS.register(RaceTraits.class);
        NeoForge.EVENT_BUS.register(RacePowers.class);
        NeoForge.EVENT_BUS.register(Eating.class);
        RaceTraits.register();
        NeoForge.EVENT_BUS.register(ClassSelection.class);
        NeoForge.EVENT_BUS.register(Progression.class);
        NeoForge.EVENT_BUS.register(Shares.class);
        NeoForge.EVENT_BUS.register(FirstSteps.class);
        NeoForge.EVENT_BUS.register(Resources.class);
        NeoForge.EVENT_BUS.register(Skills.class);
        NeoForge.EVENT_BUS.register(Abilities.class);
        NeoForge.EVENT_BUS.register(CombatEvents.class);
        NeoForge.EVENT_BUS.register(WeaponAbilities.class);
        NeoForge.EVENT_BUS.register(WeaponEvents.class);
        NeoForge.EVENT_BUS.register(BoltSeries.class);
        NeoForge.EVENT_BUS.register(UltimateWeapons.class);
        NeoForge.EVENT_BUS.register(UltimateBond.class);
        NeoForge.EVENT_BUS.register(UltimateArts.class);
        NeoForge.EVENT_BUS.register(Afflictions.class);
        NeoForge.EVENT_BUS.register(Powers.class);
        NeoForge.EVENT_BUS.register(Ranged.class);
        NeoForge.EVENT_BUS.register(Shields.class);
        NeoForge.EVENT_BUS.register(Healing.class);
        NeoForge.EVENT_BUS.register(Controls.class);
        NeoForge.EVENT_BUS.register(Barriers.class);
        NeoForge.EVENT_BUS.register(Zones.class);
        NeoForge.EVENT_BUS.register(KitEvents.class);
        NeoForge.EVENT_BUS.register(Burdens.class);
        NeoForge.EVENT_BUS.register(Dots.class);
        NeoForge.EVENT_BUS.register(Casts.class);
        NeoForge.EVENT_BUS.register(Summons.class);
        NeoForge.EVENT_BUS.register(Assassin.class);
        Assassin.register();
        Warrior.create().register();
        Barbarian.create().register();
        Archer.create().register();
        Mage.create().register();
        Healer.create().register();
        Summoner.create().register();
        NeoForge.EVENT_BUS.register(Warrior.class);
        SetBonuses.register();
        NeoForge.EVENT_BUS.register(SetBonuses.class);
        NeoForge.EVENT_BUS.register(KingsCrown.class);
        NeoForge.EVENT_BUS.register(RelicPowers.class);
        Brands.register();
        PufferfishBridge.register();

        container.registerConfig(ModConfig.Type.SERVER, Balance.SPEC);
        modBus.addListener(ModConfigEvent.Loading.class, Pathkindled::refreshBalance);
        modBus.addListener(ModConfigEvent.Reloading.class, Pathkindled::refreshBalance);

        NeoForge.EVENT_BUS.addListener(
                RegisterCommandsEvent.class, event -> DebugCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(
                RegisterCommandsEvent.class, event -> ExperienceCommand.register(event.getDispatcher()));

        LOGGER.info("Pathkindled {} loaded", container.getModInfo().getVersion());
    }

    private static void refreshBalance(ModConfigEvent event) {
        if (event.getConfig().getSpec() == Balance.SPEC) {
            Balance.refresh();
        }
    }
}
