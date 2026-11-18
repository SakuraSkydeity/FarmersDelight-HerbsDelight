package skydeity.herbs.kitchen;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import skydeity.herbs.HerbsBlocks;
import skydeity.herbs.SkydeityHerbs;

import java.util.function.Supplier;

/**
 * 玄枢厨具的方块实体类型（第 3 批）。
 *
 * <p>两个方块实体都是<b>农夫乐事的子类</b>：厨锅沿用
 * {@code CookingPotBlockEntity} 的烹饪逻辑（热源判定 / 六格输入 / 成品槽 / 经验），
 * 炉灶沿用 {@code AbstractStoveBlockEntity} 的「顶面摆食物烤」逻辑。
 * 这里只补三件农夫乐事没替我们做的事：</p>
 * <ol>
 *   <li>注册自己的类型 id（存档里的方块实体才认得我们自己的类）；</li>
 *   <li>把我们自己的 {@link XuanShuCookingPotBlockEntity#getType()} 指到本类，</li>
 *   <li>重新挂能力 —— 农夫乐事的能力只挂在它自己的类型上，不挂我们的。</li>
 * </ol>
 */
public final class HerbsBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, SkydeityHerbs.MODID);

    /** 玄枢厨锅。构造函数仍走农夫乐事的无类型版，所以 getType 要自己覆盖。 */
    public static final Supplier<BlockEntityType<XuanShuCookingPotBlockEntity>> COOKING_POT =
            BLOCK_ENTITIES.register("xuanshu_cooking_pot",
                    () -> BlockEntityType.Builder.of(XuanShuCookingPotBlockEntity::new,
                            HerbsBlocks.XUANSHU_COOKING_POT.get()).build(null));

    /** 玄枢炉灶。 */
    public static final Supplier<BlockEntityType<XuanShuStoveBlockEntity>> STOVE =
            BLOCK_ENTITIES.register("xuanshu_stove",
                    () -> BlockEntityType.Builder.of(XuanShuStoveBlockEntity::new,
                            HerbsBlocks.XUANSHU_STOVE.get()).build(null));

    /**
     * 物品自动化：<b>顶面进料、其余面出料</b>，与农夫乐事厨锅完全一致。
     *
     * <p>农夫乐事只给 {@code farmersdelight:cooking_pot} 挂了能力，我们的锅是另一个类型，
     * 所以要在这里照抄一份。</p>
     */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COOKING_POT.get(),
                (be, side) -> side == Direction.UP ? be.getInputHandler() : be.getOutputHandler());
    }

    private HerbsBlockEntities() {
    }
}
