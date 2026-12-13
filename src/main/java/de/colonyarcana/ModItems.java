package de.colonyarcana;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems
{
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ColonyArcana.MOD_ID);

    public static final DeferredItem<Item> MAGIC_RESOURCE_SCROLL =
      ITEMS.register("magic_resource_scroll", () -> new MagicResourceScrollItem(new Item.Properties().rarity(Rarity.RARE)));

    public static final DeferredItem<Item> WAREHOUSE_LIST =
      ITEMS.register("warehouse_list", () -> new WarehouseListItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> RALLY_SCROLL =
      ITEMS.register("rally_scroll", () -> new RallyScrollItem(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));

    public static final DeferredItem<BlockItem> MAGIC_MAILBOX_ITEM = ITEMS.registerSimpleBlockItem("magic_mailbox", ModBlocks.MAGIC_MAILBOX);

    private ModItems()
    {
    }
}
