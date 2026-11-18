package skydeity.herbs.effect;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import skydeity.herbs.SkydeityHerbs;

/**
 * 两个状态的实际结算（第 10 批）。
 *
 * <h2>合欢·断肠蚀骨</h2>
 * <p>挂在 {@link LivingIncomingDamageEvent}（护甲减免<b>之前</b>的那一步）上：</p>
 * <ol>
 *   <li>原始伤害被取消；</li>
 *   <li>用 {@code skydeityherbs:herbs_damage}（四项 bypass 全开）重新打一次 —— 这就是「打出的伤害是真伤」；</li>
 *   <li>再附加一次真实伤害：直接扣血（不走 {@code hurt()}，避免同一 tick 吃两道击退），
 *       扣到 0 时补一次 {@code die()}，击杀归属仍是这位玩家。</li>
 * </ol>
 * <p>自己打出的那一记真伤会再进一次本事件，靠 {@code source.is(DAMAGE_TYPE)} 直接返回，不会套娃。</p>
 *
 * <h2>合欢·归魂返生</h2>
 * <p>挂在 {@link LivingDeathEvent} 上（可取消）：带着状态的人一进死亡流程就取消死亡、回满血、
 * 传回重生点（床 / 重生锚）；没有重生点就回世界出生点。极限模式同样拦得住。
 * 等级 >1 不做任何加强，按 1 级处理。</p>
 */
@EventBusSubscriber(modid = SkydeityHerbs.MODID)
public final class HerbsEffectEvents {

    /**
     * 归魂返生的放行开关。
     *
     * <p>这条状态「不能被任何东西抹掉」（牛奶、{@code /effect clear}、模组清状态全部拦掉），
     * 只有炸牛奶在用之前把它置 true —— 服务端游戏逻辑是单线程的，用普通静态字段就够。</p>
     */
    private static boolean spawnRemovalAllowed = false;

    private HerbsEffectEvents() {
    }

    /** 炸牛奶用：连归魂返生一起清空全部状态。 */
    public static void clearAllEffects(LivingEntity entity) {
        spawnRemovalAllowed = true;
        try {
            entity.removeAllEffects();
        } finally {
            spawnRemovalAllowed = false;
        }
    }

    /** 归魂返生免疫一切常规移除；自然到期走的是 {@code MobEffectEvent.Expired}，不受影响。 */
    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        if (spawnRemovalAllowed) {
            return;
        }
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null && instance.is(HerbsEffects.SPAWN)) {
            event.setCanceled(true);
        }
    }

    // ------------------------------------------------------------------ 断肠蚀骨
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        DamageSource source = event.getSource();
        if (source.is(HerbsDamageEffect.DAMAGE_TYPE)) {
            return;                                   // 已经是我们的真伤，别再套一层
        }
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity target = event.getEntity();
        if (target == player) {
            return;
        }
        MobEffectInstance instance = player.getEffect(HerbsEffects.DAMAGE);
        if (instance == null) {
            return;
        }

        float base = event.getAmount();
        if (base <= 0.0F) {
            return;
        }
        event.setCanceled(true);

        DamageSource trueDamage = trueDamageSource(player);

        // ① 打出去的那一下整体改判为真伤
        target.hurt(trueDamage, base);

        // ② 附加一次真实伤害（每级 5 点）
        float extra = HerbsDamageEffect.EXTRA_PER_LEVEL * (instance.getAmplifier() + 1);
        if (extra > 0.0F && target.isAlive()) {
            float left = target.getHealth() - extra;
            if (left <= 0.0F) {
                target.setHealth(0.0F);
                target.die(trueDamage);
            } else {
                target.setHealth(left);
            }
        }
    }

    private static DamageSource trueDamageSource(ServerPlayer player) {
        Holder<DamageType> holder = player.level().registryAccess()
                .registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(HerbsDamageEffect.DAMAGE_TYPE);
        return new DamageSource(holder, player);
    }

    // ------------------------------------------------------------------ 归魂返生
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.isCanceled()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.hasEffect(HerbsEffects.SPAWN)) {
            return;
        }
        if (player.getServer() == null) {
            return;
        }

        event.setCanceled(true);

        // 触发即消耗：这条状态是一次性的（相当于「已经死过一次」）
        spawnRemovalAllowed = true;
        try {
            player.removeEffect(HerbsEffects.SPAWN);
        } finally {
            spawnRemovalAllowed = false;
        }

        ServerLevel level = null;
        BlockPos pos = player.getRespawnPosition();
        if (pos != null) {
            level = player.getServer().getLevel(player.getRespawnDimension());
        }
        if (level == null || pos == null) {
            level = player.getServer().overworld();
            pos = level.getSharedSpawnPos();
        }

        player.setHealth(player.getMaxHealth());
        player.clearFire();
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(level, pos.getX() + 0.5D, safeY(level, pos), pos.getZ() + 0.5D,
                player.getRespawnAngle(), 0.0F);
    }

    /** 从重生点往上找两格空气，避免直接卡进床 / 方块里。 */
    private static double safeY(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = 0; dy <= 3; dy++) {
            cursor.set(pos.getX(), pos.getY() + dy, pos.getZ());
            if (level.getBlockState(cursor).isAir() && level.getBlockState(cursor.above()).isAir()) {
                return cursor.getY();
            }
        }
        return pos.getY() + 1.0D;
    }
}
