package skydeity.herbs.decoction;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import skydeity.herbs.SkydeityHerbs;

import java.util.List;

/**
 * 限时属性 —— 原版的属性修饰符没有「持续时间」，这里自己补上。
 *
 * <p>喝下中药杯时把修饰符挂到 {@code AttributeInstance} 上（transient，不写进装备），
 * 同时把「谁挂的、加到哪个属性、多少、到期时刻」记进玩家的持久化数据；
 * 每个 tick 扫一遍，到点的就摘掉。因此：</p>
 * <ul>
 *   <li>药效过了，属性<b>自己掉回去</b>，不需要玩家做任何事；</li>
 *   <li>退出重进 / 换维度，修饰符和到期时间都还在（持久化数据跟着玩家走）；</li>
 *   <li>死亡时清空 —— 免得靠反复重生白嫖属性。</li>
 * </ul>
 *
 * <p>修饰符 id 形如 {@code skydeityherbs:herb/renshen/0}，同一味药的同一属性挂两次也不会互相顶掉。</p>
 */
@EventBusSubscriber(modid = SkydeityHerbs.MODID)
public final class HerbAttributes {

    private static final String ROOT = "SkydeityHerbAttrs";

    private HerbAttributes() {
    }

    /** 挂一条限时属性（重复调用会刷新到期时间）。 */
    public static void grant(ServerPlayer player, String herbId, int index,
                             Holder<Attribute> attribute, double amount,
                             AttributeModifier.Operation operation, int seconds) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        ResourceLocation modifierId = modifierId(herbId, index);
        long until = player.level().getGameTime() + Math.max(1, seconds) * 20L;
        instance.addOrUpdateTransientModifier(new AttributeModifier(modifierId, amount, operation));

        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(ROOT, Tag.TAG_COMPOUND);
        ListTag kept = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (!modifierId.toString().equals(entry.getString("mod"))) {
                kept.add(entry);
            }
        }
        CompoundTag entry = new CompoundTag();
        entry.putString("mod", modifierId.toString());
        entry.putString("attr", attributeId(attribute).toString());
        entry.putDouble("amount", amount);
        entry.putString("op", operation.name());
        entry.putLong("until", until);
        kept.add(entry);
        data.put(ROOT, kept);
    }

    /** 每 tick 收回过期的属性。 */
    public static void tick(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT)) {
            return;
        }
        ListTag list = data.getList(ROOT, Tag.TAG_COMPOUND);
        if (list.isEmpty()) {
            data.remove(ROOT);
            return;
        }

        long now = player.level().getGameTime();
        ListTag keep = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation modifierId = ResourceLocation.tryParse(entry.getString("mod"));
            ResourceLocation attrId = ResourceLocation.tryParse(entry.getString("attr"));
            if (modifierId == null || attrId == null) {
                continue;
            }
            Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.getHolder(attrId).orElse(null);
            if (holder == null) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(holder);
            if (now >= entry.getLong("until")) {
                if (instance != null) {
                    instance.removeModifier(modifierId);
                }
                continue;
            }
            keep.add(entry);
            // 重进存档后修饰符通常还在（transient 也会存），少了就补回去
            if (instance != null && instance.getModifier(modifierId) == null) {
                AttributeModifier.Operation op = parse(entry.getString("op"));
                instance.addTransientModifier(
                        new AttributeModifier(modifierId, entry.getDouble("amount"), op));
            }
        }
        if (keep.isEmpty()) {
            data.remove(ROOT);
        } else {
            data.put(ROOT, keep);
        }
    }

    /** 死亡时清干净。 */
    public static void clear(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        ListTag list = data.getList(ROOT, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ResourceLocation modifierId = ResourceLocation.tryParse(entry.getString("mod"));
            ResourceLocation attrId = ResourceLocation.tryParse(entry.getString("attr"));
            if (modifierId == null || attrId == null) {
                continue;
            }
            Holder<Attribute> holder = BuiltInRegistries.ATTRIBUTE.getHolder(attrId).orElse(null);
            if (holder == null) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(holder);
            if (instance != null) {
                instance.removeModifier(modifierId);
            }
        }
        data.remove(ROOT);
    }

    // ------------------------------------------------------------------ 事件

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && !player.level().isClientSide) {
            tick(player);
        }
    }

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clear(player);
        }
    }

    // ------------------------------------------------------------------ 小工具

    private static ResourceLocation modifierId(String herbId, int index) {
        return ResourceLocation.fromNamespaceAndPath(SkydeityHerbs.MODID,
                "herb/" + herbId.toLowerCase(java.util.Locale.ROOT) + "/" + index);
    }

    private static ResourceLocation attributeId(Holder<Attribute> attribute) {
        return BuiltInRegistries.ATTRIBUTE.getKey(attribute.value());
    }

    private static AttributeModifier.Operation parse(String name) {
        for (AttributeModifier.Operation operation : AttributeModifier.Operation.values()) {
            if (operation.name().equals(name)) {
                return operation;
            }
        }
        return AttributeModifier.Operation.ADD_VALUE;
    }

    /** 给界面 / 提示用：还剩多少 tick。 */
    public static long remaining(ServerPlayer player, ResourceLocation modifierId) {
        ListTag list = player.getPersistentData().getList(ROOT, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            if (modifierId.toString().equals(entry.getString("mod"))) {
                return Math.max(0L, entry.getLong("until") - player.level().getGameTime());
            }
        }
        return 0L;
    }
}
