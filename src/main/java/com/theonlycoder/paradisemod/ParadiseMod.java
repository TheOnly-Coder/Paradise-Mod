package com.theonlycoder.paradisemod;

import com.mojang.logging.LogUtils;
import com.theonlycoder.paradisemod.client.ClientEvents;
import com.theonlycoder.paradisemod.event.PortalIgnitionHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(ParadiseMod.MODID)
public class ParadiseMod {
    public static final String MODID = "paradisemod";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final ResourceKey<Level> PARADISE_LEVEL_KEY = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(MODID, "paradise")
    );

    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final RegistryObject<Block> PARA_STONE = BLOCKS.register("parastone",
            () -> new com.theonlycoder.paradisemod.block.ParaStoneBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(1.5f, 6.0f)
                    .sound(SoundType.STONE)));

    public static final RegistryObject<Item> PARA_STONE_ITEM = ITEMS.register("parastone",
            () -> new BlockItem(PARA_STONE.get(), new Item.Properties()));

    public static final RegistryObject<Block> PARADISE_FRAME = BLOCKS.register("paradise_frame",
            () -> new com.theonlycoder.paradisemod.block.ParadiseFrameBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_YELLOW)
                    .noCollission()
                    .strength(-1.0f)
                    .noLootTable()
                    .lightLevel(s -> 11)
                    .sound(SoundType.EMPTY)));

    public static final RegistryObject<CreativeModeTab> PARADISE_TAB = CREATIVE_MODE_TABS.register("paradise_tab",
            () -> CreativeModeTab.builder()
                    .withTabsBefore(CreativeModeTabs.BUILDING_BLOCKS)
                    .icon(() -> PARA_STONE.get().asItem().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(PARA_STONE.get());
                    }).build());

    public ParadiseMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::commonSetup);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        modEventBus.addListener(this::addCreative);
        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(new PortalIgnitionHandler());
        LOGGER.info("Paradise Mod initialized!");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        LOGGER.info("Paradise Mod common setup complete");
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            event.accept(PARA_STONE.get());
        }
    }

    @Mod.EventBusSubscriber(modid = MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("Paradise Mod client setup");
            MinecraftForge.EVENT_BUS.register(new ClientEvents());
        }
    }
}
