package com.enderdevelopment.stalker;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class StalkerMod implements ModInitializer {
    public static final String MOD_ID = "stalker";
    public static final Logger LOGGER = LoggerFactory.getLogger("Stalker");

    public static final EntityType<StalkerEntity> STALKER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(MOD_ID, "stalker"),
            EntityType.Builder.of(StalkerEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.78F)
                    .clientTrackingRange(8)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE,
                            Identifier.fromNamespaceAndPath(MOD_ID, "stalker"))));

    @Override
    public void onInitialize() {
        StalkerNetworking.init();
        FabricDefaultAttributeRegistry.register(STALKER, StalkerAttributes.builder());
        StalkerManager.init();
        LOGGER.info("The Stalker is watching...");
    }
}
