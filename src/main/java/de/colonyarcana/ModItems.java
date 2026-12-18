package de.colonyarcana;

import de.colonyarcana.effects.ArcanaEffect;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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

    public static final DeferredItem<Item> SOCKET_BOOK =
      ITEMS.register("socket_book", () -> new SocketBookItem(false, new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    public static final DeferredItem<Item> MAGIC_SOCKET_BOOK =
      ITEMS.register("magic_socket_book", () -> new SocketBookItem(true, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private static final Map<String, DeferredItem<Item>> BOOKS = new LinkedHashMap<>();

    static
    {
        for (final ArcanaEffect effect : ArcanaEffect.values())
        {
            for (int tier = 1; tier <= 3; tier++)
            {
                final int bookTier = tier;
                final Rarity rarity = tier == 3 ? Rarity.EPIC : tier == 2 ? Rarity.RARE : Rarity.UNCOMMON;
                BOOKS.put(key(effect, tier),
                  ITEMS.register("book_" + effect.id() + "_" + tier, () -> new EffectBookItem(effect, bookTier, new Item.Properties().stacksTo(16).rarity(rarity))));
            }
        }
    }

    private ModItems()
    {
    }

    private static String key(final ArcanaEffect effect, final int tier)
    {
        return effect.id() + "_" + tier;
    }

    public static ItemStack bookStack(final ArcanaEffect effect, final int tier)
    {
        return new ItemStack(BOOKS.get(key(effect, Mth.clamp(tier, 1, 3))).get());
    }

    public static Collection<DeferredItem<Item>> allBooks()
    {
        return BOOKS.values();
    }
}
