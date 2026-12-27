package com.pathkindled.client.weapon;

import com.pathkindled.Pathkindled;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WarBowItem;
import com.pathkindled.combat.WarCrossbowItem;
import com.pathkindled.combat.WeaponFamily;
import com.pathkindled.item.PathkindledItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(modid = Pathkindled.MOD_ID, value = Dist.CLIENT)
public final class HoldPoses {
    public static final EnumProxy<HumanoidModel.ArmPose> DRAW = pose(true, HoldPoses::draw),
            LOAD = pose(true, HoldPoses::load),
            AIM = pose(true, HoldPoses::aim),
            CARRY = pose(false, HoldPoses::carry);
    private static final float REACH = 8.2F, OUTSIDE = 1.0F;
    private static final float QUARTER = Mth.HALF_PI;

    private HoldPoses() {}

    private static EnumProxy<HumanoidModel.ArmPose> pose(boolean twoHanded, IArmPoseTransformer transformer) {
        return new EnumProxy<>(HumanoidModel.ArmPose.class, twoHanded, transformer);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPre(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        ItemStack stack = player.getMainHandItem();
        HumanoidModel.ArmPose pose = null;
        boolean uses = player.isUsingItem()
                && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && player.getUseItemRemainingTicks() > 0;
        if (stack.getItem() instanceof WarBowItem) {
            pose = uses || WeaponMoments.justLoosed(player, stack) ? DRAW.getValue() : null;
        } else if (stack.getItem() instanceof WarCrossbowItem) {
            pose = uses
                    ? LOAD.getValue()
                    : !player.swinging && (CrossbowItem.isCharged(stack) || WeaponMoments.justLoosed(player, stack))
                            ? AIM.getValue()
                            : null;
        }
        if (pose != null) {
            PlayerModel<?> model = event.getRenderer().getModel();
            boolean right = player.getMainArm() == HumanoidArm.RIGHT;
            model.rightArmPose = right ? pose : HumanoidModel.ArmPose.EMPTY;
            model.leftArmPose = right ? HumanoidModel.ArmPose.EMPTY : pose;
        }
    }

    @SubscribeEvent
    public static void onExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions carried = new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity holder, InteractionHand hand, ItemStack stack) {
                return holder.swinging && holder.swingingArm == hand ? null : CARRY.getValue();
            }
        };
        event.registerItem(
                carried,
                PathkindledItems.weapons()
                        .filter(weapon -> weapon.family().style() == WeaponFamily.Style.CASTING)
                        .map(weapon -> (Item) weapon)
                        .toArray(Item[]::new));
    }

    private static final class Body {
        final HumanoidModel<?> model;
        final ModelPart main, other;
        final float side;
        final float height, age, ease;
        final Quaternionf look;

        Body(
                HumanoidModel<?> model,
                LivingEntity entity,
                HumanoidArm arm,
                float ticks,
                float setIn,
                float yaw,
                float pitch) {
            this.model = model;
            boolean right = arm == HumanoidArm.RIGHT;
            main = right ? model.rightArm : model.leftArm;
            other = right ? model.leftArm : model.rightArm;
            side = right ? 1.0F : -1.0F;
            height = model.crouching ? 5.2F : 2.0F;
            age = entity.tickCount + partial();
            float set = Mth.clamp(ticks / setIn, 0.0F, 1.0F);
            ease = set * set * (3.0F - 2.0F * set);
            look = new Quaternionf().rotationY(yaw).rotateX(pitch);
        }

        void twist(float yaw, float more) {
            float turn = Mth.clamp(yaw - side * more, -1.1F, 1.1F) * ease;
            model.body.yRot = turn;
            model.rightArm.x = -Mth.cos(turn) * 5.0F;
            model.rightArm.z = Mth.sin(turn) * 5.0F;
            model.leftArm.x = Mth.cos(turn) * 5.0F;
            model.leftArm.z = -Mth.sin(turn) * 5.0F;
        }

        void stance(LivingEntity entity, float ahead) {
            float still = (1.0F - Mth.clamp(entity.walkAnimation.speed(partial()) * 4.0F, 0.0F, 1.0F)) * ease;
            ModelPart front = side > 0.0F ? model.rightLeg : model.leftLeg,
                    back = side > 0.0F ? model.leftLeg : model.rightLeg;
            front.xRot -= ahead * still;
            back.xRot += ahead * still;
            front.yRot += side * 0.12F * still;
            back.yRot -= side * 0.30F * still;
        }

        Vector3f way(float x, float y, float z) {
            return look.transform(new Vector3f(x, y, z));
        }

        Vector3f reach(ModelPart arm, Quaternionf turn, Vector3f fist, float slide) {
            float outside = arm == model.rightArm ? -OUTSIDE : OUTSIDE;
            Vector3f held = turn.transform(new Vector3f(outside, REACH, 0.0F));
            if (fist != null) {
                float dx = fist.x - held.x - arm.x, dz = fist.z - held.z - arm.z, far = Mth.sqrt(dx * dx + dz * dz);
                float share = far > slide ? slide / far : 1.0F;
                arm.x += dx * share * ease;
                arm.z += dz * share * ease;
            }
            Vector3f angles = angles(turn);
            // undo the crouch and breathing offsets that come after the pose, an aiming arm has to stay still
            float mirror = arm == model.rightArm ? 1.0F : -1.0F;
            float addX = (model.crouching ? 0.4F : 0.0F) + mirror * Mth.sin(age * 0.067F) * 0.05F,
                    addZ = mirror * (Mth.cos(age * 0.09F) * 0.05F + 0.05F);
            arm.xRot = Mth.lerp(ease, arm.xRot, angles.x - addX);
            arm.yRot = Mth.lerp(ease, arm.yRot, angles.y);
            arm.zRot = Mth.lerp(ease, arm.zRot, angles.z - addZ);
            return new Vector3f(arm.x, height, arm.z).add(held);
        }

        Quaternionf towards(ModelPart arm, Vector3f place) {
            Vector3f shoulder = new Vector3f(arm.x, height, arm.z);
            float outside = arm == model.rightArm ? -OUTSIDE : OUTSIDE;
            Quaternionf turn = hanging(new Vector3f(place).sub(shoulder));
            return hanging(new Vector3f(place).sub(shoulder).sub(turn.transform(new Vector3f(outside, 0.0F, 0.0F))));
        }

        private static Quaternionf hanging(Vector3f way) {
            way.normalize();
            return new Quaternionf()
                    .rotationY((float) Mth.atan2(-way.x, -way.z))
                    .rotateX(-(float) Math.acos(Mth.clamp(way.y, -1.0F, 1.0F)));
        }
    }

    // ModelPart turns about x, then y, then z. The JOML version of the game gets this conversion wrong.
    public static Vector3f angles(Quaternionf turn) {
        Matrix3f matrix = turn.get(new Matrix3f());
        return new Vector3f(
                (float) Mth.atan2(matrix.m12(), matrix.m22()),
                (float) Math.asin(Mth.clamp(-matrix.m02(), -1.0F, 1.0F)),
                (float) Mth.atan2(matrix.m01(), matrix.m00()));
    }

    private static float partial() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
    }

    private static float used(LivingEntity entity) {
        return entity.isUsingItem() ? entity.getTicksUsingItem() + partial() : 1000.0F;
    }

    private static void draw(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ItemStack stack = entity.getMainHandItem();
        if (!(stack.getItem() instanceof WarBowItem bow)) {
            return;
        }
        boolean drawing = entity.isUsingItem();
        float drawn = drawing
                ? Mth.lerp(
                        partial(),
                        bow.drawn(entity, Math.max(0, entity.getTicksUsingItem() - 1)),
                        bow.drawn(entity, entity.getTicksUsingItem()))
                : 1.0F;
        Body body = new Body(model, entity, arm, used(entity), 4.0F, model.head.yRot, model.head.xRot);
        body.twist(model.head.yRot, 0.5F);
        body.stance(entity, 0.24F);
        boolean flat = WeaponMoments.holdsBreath(entity);
        Quaternionf along = new Quaternionf(body.look).rotateX(-QUARTER).rotateY(flat ? body.side * 1.35F : 0.0F);
        Vector3f ahead = body.way(0.0F, 0.0F, -1.0F);
        float level = Math.max(0.2F, Mth.sqrt(ahead.x * ahead.x + ahead.z * ahead.z));
        body.main.x += ahead.x / level * 1.5F * body.ease;
        body.main.z += ahead.z / level * 1.5F * body.ease;
        Vector3f grip = body.reach(body.main, along, null, 0.0F);
        boolean longBow = bow.family() == WeaponFamily.LONG_BOW;
        float nock = 0.92F * (drawing ? Mth.lerp(drawn, longBow ? 4.4F : 3.5F, longBow ? 11.4F : 10.4F) : 12.0F);
        Vector3f up = along.transform(new Vector3f(0.0F, 0.0F, -1.0F));
        Vector3f string = new Vector3f(grip).add(up.mul(2.3F)).sub(new Vector3f(ahead).mul(nock));
        body.other.x += body.model.body.yRot == 0.0F ? 0.0F : -Mth.sin(body.model.body.yRot) * 2.0F * body.ease;
        body.other.z -= Mth.cos(body.model.body.yRot) * 2.0F * body.ease;
        body.reach(body.other, body.towards(body.other, string), string, 2.5F);
    }

    private static void load(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ItemStack stack = entity.getMainHandItem();
        if (!(stack.getItem() instanceof WarCrossbowItem crossbow)) {
            return;
        }
        float ticks = used(entity), share = Mth.clamp(ticks / crossbow.loading(stack, entity), 0.0F, 1.0F);
        Body body = new Body(model, entity, arm, ticks, 5.0F, model.head.yRot * 0.6F, 0.52F);
        body.twist(model.head.yRot * 0.6F, -0.35F);
        body.stance(entity, -0.18F);
        Quaternionf along =
                new Quaternionf(body.look).rotateY(-body.side * 0.30F).rotateX(-QUARTER);
        Vector3f grip = body.reach(body.main, along, null, 0.0F);
        Vector3f ahead = along.transform(new Vector3f(0.0F, 1.0F, 0.0F)),
                up = along.transform(new Vector3f(0.0F, 0.0F, -1.0F)),
                inner = along.transform(new Vector3f(body.side, 0.0F, 0.0F));
        boolean heavy = crossbow.family() == WeaponFamily.HEAVY_CROSSBOW;
        Vector3f hand = new Vector3f(grip);
        if (heavy) {
            float turned = share * Mth.TWO_PI * 5.0F;
            hand.add(new Vector3f(ahead).mul(-3.6F + 1.6F * Mth.sin(turned)))
                    .add(new Vector3f(up).mul(2.8F + 1.6F * Mth.cos(turned)))
                    .add(new Vector3f(inner).mul(3.6F));
        } else {
            float pushed = Mth.sin(share * Mth.TWO_PI * 5.0F);
            hand.add(new Vector3f(ahead).mul(0.6F + 2.2F * pushed))
                    .add(new Vector3f(up).mul(4.4F))
                    .add(new Vector3f(inner).mul(2.2F));
        }
        if (share >= 1.0F) {
            hand = new Vector3f(grip).add(new Vector3f(ahead).mul(5.0F)).add(new Vector3f(inner).mul(0.6F));
        }
        body.reach(body.other, body.towards(body.other, hand), hand, 2.5F);
    }

    private static void aim(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ItemStack stack = entity.getMainHandItem();
        if (!(stack.getItem() instanceof WarCrossbowItem crossbow)) {
            return;
        }
        Body body = new Body(model, entity, arm, 1000.0F, 1.0F, model.head.yRot, model.head.xRot);
        body.twist(model.head.yRot, -0.62F);
        body.stance(entity, -0.24F);
        Quaternionf along = new Quaternionf(body.look).rotateX(-QUARTER);
        Vector3f ahead = body.way(0.0F, 0.0F, -1.0F),
                up = body.way(0.0F, -1.0F, 0.0F),
                inner = body.way(body.side, 0.0F, 0.0F);
        float kick = WeaponMoments.kick(entity, stack, partial());
        body.main.x -= ahead.x * kick * 1.6F;
        body.main.z -= ahead.z * kick * 1.6F;
        Vector3f grip = body.reach(body.main, along, null, 0.0F);
        Vector3f hand = new Vector3f(grip)
                .add(new Vector3f(ahead).mul(5.4F))
                .add(new Vector3f(up).mul(-0.4F))
                .add(new Vector3f(inner).mul(0.4F));
        if (crossbow.family() == WeaponFamily.REPEATING_CROSSBOW && kick > 0.0F) {
            Vector3f lever = new Vector3f(grip)
                    .add(new Vector3f(ahead).mul(1.0F))
                    .add(new Vector3f(up).mul(4.2F))
                    .add(new Vector3f(inner).mul(2.0F));
            hand.lerp(lever, Mth.sin(kick * Mth.PI));
        }
        body.reach(body.other, body.towards(body.other, hand), hand, 2.5F);
    }

    private static void carry(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm) {
        ModelPart part = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
        ItemStack stack = (arm == entity.getMainArm()) ? entity.getMainHandItem() : entity.getOffhandItem();
        if (!(stack.getItem() instanceof PathkindledWeapon weapon)) {
            return;
        }
        float swing = part.xRot, breath = Mth.sin((entity.tickCount + partial()) * 0.08F);
        switch (weapon.family()) {
            case SPELL_STAFF, HOLY_STAFF, MAGIC_SKULL -> {
                part.xRot = -0.92F + swing * 0.22F;
                part.yRot = side * 0.10F;
                part.zRot = side * 0.06F;
            }
            case SPELL_BOOK -> {
                part.xRot = -1.12F + swing * 0.12F + breath * 0.02F;
                part.yRot = -side * 0.42F;
            }
            default -> {}
        }
    }
}
