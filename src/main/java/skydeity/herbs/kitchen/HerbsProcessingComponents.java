package skydeity.herbs.kitchen;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.SkydeityHerbs;

import java.util.function.Supplier;

/**
 * 炮制品的数据组件（第 54 批）。
 *
 * <p>用户的口径是「晒好的和没晒好的<b>公用一个物品</b>，只是属性不同」——所以不另开一件
 * {@code dried_xxx}，而是给每件炮制品挂一个 {@link #DRIED} 布尔：没有这个组件 = 生的（还要晒），
 * 有且为 true = 已炮制。创造栏只放已炮制那一版，合成食物也只认已炮制的。</p>
 */
public final class HerbsProcessingComponents {

    public static final DeferredRegister<DataComponentType<?>> COMPONENTS =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, SkydeityHerbs.MODID);

    /** 炮制品是否已经晒过。 */
    public static final Supplier<DataComponentType<Boolean>> DRIED =
            COMPONENTS.register("dried", () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    private HerbsProcessingComponents() {
    }
}
