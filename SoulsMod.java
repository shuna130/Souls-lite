package dev.souls;

import dev.souls.common.Soul;
import dev.souls.common.SoulItem;
import dev.souls.net.Net;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

@Mod(SoulsMod.MODID)
public class SoulsMod {
    public static final String MODID = "souls";

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    /** Семь предметов-душ (индексы 0..6 совпадают с Soul). */
    public static final List<RegistryObject<Item>> SOUL_ITEMS = new ArrayList<>();
    static {
        for (Soul s : Soul.values()) {
            if (s == Soul.RAINBOW) continue;
            SOUL_ITEMS.add(ITEMS.register(s.item, () -> new SoulItem(s)));
        }
    }

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.souls"))
            .icon(() -> new ItemStack(SOUL_ITEMS.get(0).get()))
            .displayItems((p, out) -> { for (RegistryObject<Item> i : SOUL_ITEMS) out.accept(i.get()); })
            .build());

    public SoulsMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        TABS.register(bus);
        bus.addListener(this::common);
    }

    private void common(FMLCommonSetupEvent e) { e.enqueueWork(Net::init); }
}
