package com.tacticalops;

import com.tacticalops.item.GunItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.ArmorMaterials;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.SwordItem;
import net.minecraft.item.ToolMaterials;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public final class TacticalItems {
    public static final Item RIFLE = register("rifle", new GunItem(settings(), 6.0F, 4.2, 12));
    public static final Item SMG = register("smg", new GunItem(settings(), 3.0F, 3.8, 4));
    public static final Item PISTOL = register("pistol", new GunItem(settings(), 4.0F, 2.8, 8));
    public static final Item KNIFE = register("knife", new SwordItem(ToolMaterials.IRON, 3, -2.0F, settings()));
    public static final Item VEST = register("vest", new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.CHESTPLATE, settings()));
    public static final Item HELMET = register("helmet", new ArmorItem(ArmorMaterials.IRON, ArmorItem.Type.HELMET, settings()));

    private TacticalItems() {
    }

    private static Item.Settings settings() {
        return new Item.Settings().maxCount(1);
    }

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(TacticalOps.MOD_ID, name), item);
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            entries.add(RIFLE);
            entries.add(SMG);
            entries.add(PISTOL);
            entries.add(KNIFE);
            entries.add(VEST);
            entries.add(HELMET);
        });
    }

    public static Item byBuyId(String id) {
        return switch (id) {
            case "rifle" -> RIFLE;
            case "smg" -> SMG;
            case "pistol" -> PISTOL;
            case "vest" -> VEST;
            case "helmet" -> HELMET;
            default -> null;
        };
    }

    public static int price(String id) {
        return switch (id) {
            case "rifle" -> 2700;
            case "smg" -> 1500;
            case "pistol" -> 200;
            case "vest" -> 650;
            case "helmet" -> 300;
            default -> -1;
        };
    }

    public static boolean isTactical(Item item) {
        return item == RIFLE || item == SMG || item == PISTOL || item == KNIFE || item == VEST || item == HELMET;
    }
}
