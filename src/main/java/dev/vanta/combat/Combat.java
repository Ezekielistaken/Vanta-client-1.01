package dev.vanta.combat;

import dev.vanta.module.*;
import dev.vanta.module.Module;
import net.minecraft.block.BedBlock;
import net.minecraft.block.Blocks;
import net.minecraft.block.RespawnAnchorBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.World;

import java.util.function.Consumer;
import java.util.function.Predicate;

public final class Combat {
    public static Module reach, velocity, criticals, wtap, hitboxes, autoWeapon;
    public static Setting.Slider reachExtra, velocityH, velocityV, hitboxExpand;
    private static int ticks, sprintReset;

    /* ---------- framework ---------- */
    private static class Test extends Module {
        final Consumer<MinecraftClient> tick;
        Test(String name, String desc, Consumer<MinecraftClient> tick) {
            super(name, desc, Category.COMBAT);
            this.tick = tick;
            ModuleRegistry.register(this);
        }
    }
    private static Test mod(String n, String d, Consumer<MinecraftClient> tick) { return new Test(n, d, tick); }
    private static Setting.Slider slider(Module m, String n, double v, double min, double max) {
        var s = new Setting.Slider(n, v, min, max); m.add(s); return s;
    }
    private static Setting.Toggle option(Module m, String n, boolean v) {
        var s = new Setting.Toggle(n, v); m.add(s); return s;
    }
    public static boolean active(Module m) { return m != null && m.isEnabled() && Guard.allowed(); }

    public static void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null || !Guard.allowed()) return;
        ticks++;
        for (Module m : ModuleRegistry.in(Category.COMBAT))
            if (m.isEnabled() && m instanceof Test t) t.tick.accept(mc);
        if (sprintReset > 0) mc.player.setSprinting(--sprintReset == 0);
    }

    /* ---------- hooks used by mixins ---------- */
    public static void beforeAttack(Entity target) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (active(autoWeapon) && target instanceof LivingEntity) pickWeapon(mc);
        if (active(wtap) && mc.player.isSprinting()) sprintReset = 2;
    }

    /* ---------- helpers ---------- */
    private static boolean every(double delay) { return ticks % Math.max(1, (int) Math.round(delay)) == 0; }

    private static LivingEntity target(MinecraftClient mc, double range, boolean playersOnly) {
        LivingEntity best = null;
        for (Entity e : mc.world.getEntities()) {
            if (e == mc.player || !(e instanceof LivingEntity l) || !l.isAlive() || playersOnly && !(e instanceof PlayerEntity)) continue;
            double d = mc.player.squaredDistanceTo(e);
            if (d <= range * range && (best == null || d < mc.player.squaredDistanceTo(best))) best = l;
        }
        return best;
    }
    private static void look(MinecraftClient mc, Vec3d to, float speed) {
        Vec3d d = to.subtract(mc.player.getEyePos());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        mc.player.setYaw(mc.player.getYaw() + MathHelper.wrapDegrees(yaw - mc.player.getYaw()) * speed);
        mc.player.setPitch(mc.player.getPitch() + (pitch - mc.player.getPitch()) * speed);
    }
    private static Vec3d chest(Entity e) { return new Vec3d(e.getX(), e.getY() + e.getHeight() * 0.6, e.getZ()); }
    private static void attack(MinecraftClient mc, Entity e) {
        mc.interactionManager.attackEntity(mc.player, e);
        mc.player.swingHand(Hand.MAIN_HAND);
    }
    private static boolean charged(MinecraftClient mc) { return mc.player.getAttackCooldownProgress(0) >= 1; }

    private static boolean hold(MinecraftClient mc, Predicate<ItemStack> wanted) {
        for (int i = 0; i < 9; i++)
            if (wanted.test(mc.player.getInventory().getStack(i))) {
                mc.player.getInventory().setSelectedSlot(i);
                return true;
            }
        return false;
    }
    private static boolean hold(MinecraftClient mc, Item item) { return hold(mc, s -> s.isOf(item)); }

    private static boolean near(MinecraftClient mc, BlockPos p) {
        return mc.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(p)) <= 20;
    }
    private static boolean use(MinecraftClient mc, BlockPos p, Direction side) {
        Vec3d hit = Vec3d.ofCenter(p).add(side.getOffsetX() * 0.5, side.getOffsetY() * 0.5, side.getOffsetZ() * 0.5);
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, new BlockHitResult(hit, side, p, false));
        mc.player.swingHand(Hand.MAIN_HAND);
        return true;
    }
    /** Places the held block into pos by clicking a solid neighbour. */
    private static boolean place(MinecraftClient mc, BlockPos pos) {
        if (!near(mc, pos) || !mc.world.getBlockState(pos).isReplaceable()) return false;
        for (Direction d : Direction.values()) {
            BlockPos n = pos.offset(d);
            if (!mc.world.getBlockState(n).isReplaceable()) return use(mc, n, d.getOpposite());
        }
        return false;
    }
    private static void click(MinecraftClient mc, int slot, int button, SlotActionType type) {
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, button, type, mc.player);
    }
    private static double stat(ItemStack stack, EquipmentSlot slot, boolean damage) {
        var mods = stack.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
        double[] sum = {0};
        if (mods != null) mods.applyModifiers(slot, (attr, mod) -> {
            if (damage ? attr.equals(EntityAttributes.ATTACK_DAMAGE)
                    : attr.equals(EntityAttributes.ARMOR) || attr.equals(EntityAttributes.ARMOR_TOUGHNESS)) sum[0] += mod.value();
        });
        return sum[0];
    }
    private static void pickWeapon(MinecraftClient mc) {
        var inv = mc.player.getInventory();
        int best = inv.getSelectedSlot();
        for (int i = 0; i < 9; i++)
            if (stat(inv.getStack(i), EquipmentSlot.MAINHAND, true) > stat(inv.getStack(best), EquipmentSlot.MAINHAND, true)) best = i;
        inv.setSelectedSlot(best);
    }

    /* ---------- the 20 modules ---------- */
    public static void register() {
        killAura();
        autoCrystal();

        mod("Auto Totem", "Refills offhand totem", mc -> {
            if (mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) return;
            for (int i = 9; i < 45; i++)
                if (mc.player.playerScreenHandler.getSlot(i).getStack().isOf(Items.TOTEM_OF_UNDYING)) {
                    click(mc, i, 40, SlotActionType.SWAP);
                    return;
                }
        });

        reach = mod("Reach", "Longer hits", mc -> {});
        reachExtra = slider(reach, "Extra blocks", 0.5, 0, 3);
        velocity = mod("Velocity", "Less knockback", mc -> {});
        velocityH = slider(velocity, "Horizontal", 0.5, 0, 1);
        velocityV = slider(velocity, "Vertical", 1, 0, 1);
        criticals = mod("Criticals", "Forces critical hits", mc -> {});

        Module[] aim = new Module[1];
        Setting.Slider[] a = new Setting.Slider[2];
        aim[0] = mod("Aim Assist", "Guides aim", mc -> {
            var t = target(mc, a[0].value, false);
            if (t != null && mc.options.attackKey.isPressed()) look(mc, chest(t), (float) a[1].value);
        });
        a[0] = slider(aim[0], "Range", 4.5, 2, 8);
        a[1] = slider(aim[0], "Strength", 0.15, 0.02, 1);

        mod("Trigger Bot", "Hits what you aim at", mc -> {
            if (mc.targetedEntity instanceof LivingEntity l && l.isAlive() && charged(mc)) attack(mc, l);
        });

        Setting.Slider[] cps = new Setting.Slider[1];
        var clicker = mod("Auto Clicker", "Clicks while you hold attack", mc -> {
            if (!mc.options.attackKey.isPressed() || !every(20 / cps[0].value)) return;
            if (mc.targetedEntity != null) attack(mc, mc.targetedEntity);
            else mc.player.swingHand(Hand.MAIN_HAND);
        });
        cps[0] = slider(clicker, "Clicks per second", 10, 1, 20);

        mod("Auto Armor", "Equips best armor", mc -> {
            if (!every(5)) return;
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            var handler = mc.player.playerScreenHandler;
            for (int i = 9; i < 45; i++) {
                ItemStack s = handler.getSlot(i).getStack();
                var eq = s.get(DataComponentTypes.EQUIPPABLE);
                if (eq == null) continue;
                for (int n = 0; n < 4; n++) {
                    if (eq.slot() != slots[n]) continue;
                    ItemStack worn = handler.getSlot(5 + n).getStack();
                    if (stat(s, slots[n], false) <= stat(worn, slots[n], false)) continue;
                    if (worn.isEmpty()) click(mc, i, 0, SlotActionType.QUICK_MOVE);
                    else {
                        click(mc, i, 0, SlotActionType.PICKUP);
                        click(mc, 5 + n, 0, SlotActionType.PICKUP);
                        click(mc, i, 0, SlotActionType.PICKUP);
                    }
                    return;
                }
            }
        });

        autoWeapon = mod("Auto Weapon", "Picks best weapon on attack", mc -> {});

        mod("Surround", "Boxes you in obsidian", mc -> {
            BlockPos feet = mc.player.getBlockPos();
            for (Direction d : Direction.Type.HORIZONTAL) {
                BlockPos p = feet.offset(d);
                if (mc.world.getBlockState(p).isReplaceable() && hold(mc, Items.OBSIDIAN) && place(mc, p)) return;
            }
        });

        mod("Auto Trap", "Traps enemies", mc -> {
            var t = target(mc, 4.5, true);
            if (t == null || !every(2)) return;
            BlockPos base = t.getBlockPos();
            for (int y = 0; y <= 2; y++)
                for (Direction d : Direction.Type.HORIZONTAL) {
                    BlockPos p = base.up(y).offset(d);
                    if (mc.world.getBlockState(p).isReplaceable() && hold(mc, Items.OBSIDIAN) && place(mc, p)) return;
                }
            if (hold(mc, Items.OBSIDIAN)) place(mc, base.up(2));
        });

        mod("Bow Aimbot", "Aims drawn arrows", mc -> {
            if (!mc.player.isUsingItem() || !(mc.player.getActiveItem().getItem() instanceof BowItem)) return;
            var t = target(mc, 60, false);
            if (t == null) return;
            double v = BowItem.getPullProgress(mc.player.getItemUseTime()) * 3, g = 0.05;
            Vec3d d = chest(t).subtract(mc.player.getEyePos());
            double x = Math.hypot(d.x, d.z), root = v * v * v * v - g * (g * x * x + 2 * d.y * v * v);
            if (root < 0 || x < 0.1) return;
            double angle = Math.atan((v * v - Math.sqrt(root)) / (g * x));
            look(mc, mc.player.getEyePos().add(d.x, x * Math.tan(angle), d.z), 1);
        });

        anchorAura();
        bedAura();

        wtap = mod("W-Tap", "Resets sprint for knockback", mc -> {});

        mod("Auto Web", "Cobwebs enemies", mc -> {
            var t = target(mc, 4.5, true);
            if (t != null && every(5) && mc.world.getBlockState(t.getBlockPos()).isReplaceable() && hold(mc, Items.COBWEB))
                place(mc, t.getBlockPos());
        });

        hitboxes = mod("Hitboxes", "Enlarges targets", mc -> {});
        hitboxExpand = slider(hitboxes, "Expand", 0.2, 0, 1);

        autoGap();
    }

    private static void killAura() {
        Setting.Slider[] range = new Setting.Slider[1];
        Setting.Toggle[] opt = new Setting.Toggle[2];
        var m = mod("Kill Aura", "Auto-attacks", mc -> {
            var t = target(mc, range[0].value, opt[1].value);
            if (t == null || !charged(mc)) return;
            if (opt[0].value) look(mc, chest(t), 1);
            attack(mc, t);
        });
        range[0] = slider(m, "Range", 3.5, 2, 6);
        opt[0] = option(m, "Rotate", true);
        opt[1] = option(m, "Players only", false);
    }

    private static void autoCrystal() {
        Setting.Slider[] delay = new Setting.Slider[1];
        var m = mod("Auto Crystal", "Uses End Crystals", mc -> {
            var t = target(mc, 6, true);
            if (t == null || !every(delay[0].value)) return;
            for (Entity e : mc.world.getEntities())
                if (e instanceof EndCrystalEntity && mc.player.squaredDistanceTo(e) <= 20 && e.squaredDistanceTo(t) <= 36) {
                    attack(mc, e);
                    return;
                }
            BlockPos c = t.getBlockPos();
            for (BlockPos p : BlockPos.iterate(c.add(-2, -2, -2), c.add(2, 0, 2))) {
                var s = mc.world.getBlockState(p);
                if ((s.isOf(Blocks.OBSIDIAN) || s.isOf(Blocks.BEDROCK)) && mc.world.getBlockState(p.up()).isAir() && near(mc, p)
                        && hold(mc, Items.END_CRYSTAL)) {
                    use(mc, p.toImmutable(), Direction.UP);
                    return;
                }
            }
        });
        delay[0] = slider(m, "Delay (ticks)", 4, 1, 20);
    }

    private static void anchorAura() {
        mod("Anchor Aura", "Uses Respawn Anchors", mc -> {
            var t = target(mc, 5, true);
            if (t == null || !every(3) || mc.world.getRegistryKey() == World.NETHER) return;
            BlockPos c = t.getBlockPos();
            for (BlockPos p : BlockPos.iterate(c.add(-2, -1, -2), c.add(2, 2, 2))) {
                var s = mc.world.getBlockState(p);
                if (!s.isOf(Blocks.RESPAWN_ANCHOR) || !near(mc, p)) continue;
                boolean empty = s.get(RespawnAnchorBlock.CHARGES) == 0;
                if (hold(mc, i -> empty == i.isOf(Items.GLOWSTONE))) use(mc, p.toImmutable(), Direction.UP);
                return;
            }
            for (Direction d : Direction.Type.HORIZONTAL)
                if (mc.world.getBlockState(c.offset(d)).isReplaceable() && hold(mc, Items.RESPAWN_ANCHOR) && place(mc, c.offset(d))) return;
        });
    }

    private static void bedAura() {
        mod("Bed Aura", "Uses exploding beds", mc -> {
            var t = target(mc, 5, true);
            if (t == null || !every(4) || mc.world.getRegistryKey() == World.OVERWORLD) return;
            BlockPos c = t.getBlockPos();
            for (BlockPos p : BlockPos.iterate(c.add(-2, -1, -2), c.add(2, 2, 2)))
                if (mc.world.getBlockState(p).getBlock() instanceof BedBlock && near(mc, p)) {
                    use(mc, p.toImmutable(), Direction.UP);
                    return;
                }
            for (Direction d : Direction.Type.HORIZONTAL)
                if (mc.world.getBlockState(c.offset(d)).isReplaceable() && hold(mc, s -> s.getItem() instanceof BedItem)
                        && place(mc, c.offset(d))) return;
        });
    }

    private static void autoGap() {
        Setting.Slider[] hp = new Setting.Slider[1];
        boolean[] eating = {false};
        Module m = new Test("Auto Gap", "Eats golden apples", mc -> {
            boolean want = mc.player.getHealth() <= hp[0].value && hold(mc, Items.GOLDEN_APPLE);
            if (want || eating[0]) mc.options.useKey.setPressed(want);
            eating[0] = want;
        }) {
            @Override protected void onDisable() {
                if (eating[0]) MinecraftClient.getInstance().options.useKey.setPressed(false);
                eating[0] = false;
            }
        };
        hp[0] = slider(m, "Below health", 12, 2, 19);
    }
}
