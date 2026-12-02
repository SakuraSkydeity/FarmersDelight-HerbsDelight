package skydeity.herbs.decoction;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.SkydeityHerbs;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * 中药杯的数据组件：<b>这杯里放了哪几味药</b>（存 id，不存 ItemStack ——
 * 物品改名 / 换材质都不会让一杯熬好的药变成另一杯）。
 */
public final class HerbsDecoctionComponents {

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SkydeityHerbs.MODID);

    public static final Supplier<DataComponentType<List<String>>> HERBS =
            COMPONENTS.register("herbs", () -> DataComponentType.<List<String>>builder()
                    .persistent(Codec.STRING.listOf())
                    .networkSynchronized(ByteBufCodecs.collection(ArrayList::new, ByteBufCodecs.STRING_UTF8))
                    .build());

    private HerbsDecoctionComponents() {
    }
}
