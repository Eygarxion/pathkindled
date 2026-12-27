package com.pathkindled.client.motion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.pathkindled.client.weapon.HandPlacement;
import com.pathkindled.client.weapon.HoldPoses;
import com.pathkindled.combat.PathkindledWeapon;
import com.pathkindled.combat.WarBowItem;
import dev.kosmx.playerAnim.api.TransformType;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.core.util.Vec3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class MotionPlayer implements IAnimation {
    private static final int[] TURNED_ABOUT = {
        Motion.HEAD,
        Motion.TORSO,
        Motion.LEFT_ARM,
        Motion.RIGHT_ARM,
        Motion.LEFT_LEG,
        Motion.RIGHT_LEG,
        Motion.LEFT_ITEM,
        Motion.RIGHT_ITEM
    };
    private static final Vector3f EYE = new Vector3f(0.0F, -3.7F, 0.0F), SHOULDERS = new Vector3f(0.0F, 2.0F, 0.0F);
    private static final float HIPS = 12.0F;
    private static final float ARM = 8.2F;
    private static final Vector3f FIST = new Vector3f(0.0F, -2.0F / 16.0F, 1.8F / 16.0F);
    private static final Quaternionf HELD =
            new Quaternionf().rotationX(-Mth.HALF_PI).rotateY(Mth.PI);
    private static final float STAFF_LEAN = 36.0F * Mth.DEG_TO_RAD, OWN_LEAN = 40.0F * Mth.DEG_TO_RAD;
    private static final float CLOTH_LAGS = 1.5F;
    private static final int LONGEST_FALL = 40;
    private static final FirstPersonConfiguration BOTH_ARMS = new FirstPersonConfiguration(true, true, true, true);

    public final Motion motion;
    public final String name;
    private final AbstractClientPlayer player;
    private final boolean about;
    private final MotionPlayer before;
    private final IAnimation firstPerson;
    private final float fixed;
    private float room = -1.0F, roomBefore;
    private int age;
    private int waited;
    private boolean waiting;
    private double lastY, fallen;
    private boolean stopped;
    private int fading;
    private final float[] near = {1.0F, 1.0F};
    private final BakedModel[] measured = new BakedModel[2];

    public MotionPlayer(
            AbstractClientPlayer player, String name, Motion motion, MotionPlayer before, IAnimation firstPerson) {
        this.player = player;
        this.name = name;
        this.motion = motion;
        this.before = before;
        this.firstPerson = motion.keepsFirstPerson ? firstPerson : null;
        if (before != null) {
            before.freeze();
        }
        this.about = player.getMainArm() == HumanoidArm.LEFT;
        if (!player.isPassenger()) {
            player.yBodyRot = player.yBodyRotO = player.getYHeadRot();
        }
        this.lastY = player.getY();
        this.fixed = Float.NaN;
    }

    private MotionPlayer(AbstractClientPlayer player, String name, Motion motion, float at) {
        this.player = player;
        this.name = name;
        this.motion = motion;
        this.about = player.getMainArm() == HumanoidArm.LEFT;
        this.before = null;
        this.firstPerson = null;
        this.fixed = Mth.clamp(at, 0.0F, motion.ticks);
    }

    public static MotionPlayer moment(AbstractClientPlayer player, String name, float at) {
        Motion motion = Motion.of(name);
        return motion == null ? null : new MotionPlayer(player, name, motion, at);
    }

    private void freeze() {
        waiting = true;
    }

    @Override
    public void tick() {
        if (firstPerson != null) {
            firstPerson.tick();
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (player == minecraft.player) {
            HitResult before = minecraft.hitResult;
            float free = before == null || before.getType() == HitResult.Type.MISS
                    ? 64.0F
                    : (float) before.getLocation().distanceTo(player.getEyePosition()) * 17.0F - 3.5F;
            roomBefore = room < 0.0F ? free : room;
            room = Mth.lerp(0.45F, roomBefore, free);
        }
        fallen = lastY - player.getY();
        lastY = player.getY();
        if (waiting) {
            waiting = !stopped && waited++ < LONGEST_FALL && !nearGround();
            face();
            return;
        }
        age++;
        waiting = !stopped && age == motion.waits && !nearGround();
        if (age == motion.ticks + 1 && motion.arms && player == Minecraft.getInstance().player) {
            var hands = Minecraft.getInstance().gameRenderer.itemInHandRenderer;
            hands.itemUsed(InteractionHand.MAIN_HAND);
            hands.itemUsed(InteractionHand.OFF_HAND);
            HandPlacement.comesUp();
        }
        if (stopped) {
            fading++;
        } else if (age < motion.ticks) {
            face();
        }
    }

    private void face() {
        if (!player.isPassenger()) {
            player.yBodyRot = player.getYHeadRot();
        }
    }

    private boolean nearGround() {
        if (player.onGround() || player.isPassenger()) {
            return true;
        }
        if (fallen <= 0.02) {
            return false;
        }
        int ticks = motion.lands - motion.waits;
        double reach = fallen * ticks + 0.04 * ticks * (ticks + 1);
        Vec3 from = player.position().add(0.0, 0.1, 0.0);
        return player.level()
                        .clip(new ClipContext(
                                from,
                                from.add(0.0, -reach - 0.1, 0.0),
                                ClipContext.Block.COLLIDER,
                                ClipContext.Fluid.NONE,
                                player))
                        .getType()
                != HitResult.Type.MISS;
    }

    public void stop() {
        stopped = true;
    }

    @Override
    public boolean isActive() {
        if (!Float.isNaN(fixed)) {
            return true;
        }
        return age <= motion.ticks + motion.fadeOut && fading <= motion.fadeOut;
    }

    public float time(float partial) {
        return !Float.isNaN(fixed) ? fixed : waiting ? age : age + partial;
    }

    private float weight(float partial) {
        if (!Float.isNaN(fixed)) {
            return 1.0F;
        }
        float at = time(partial), in = motion.fadeIn == 0 ? 1.0F : Mth.clamp(at / motion.fadeIn, 0.0F, 1.0F);
        float out = motion.fadeOut == 0
                ? at <= motion.ticks ? 1.0F : 0.0F
                : Mth.clamp(1.0F - (at - motion.ticks) / motion.fadeOut, 0.0F, 1.0F);
        float gone = stopped ? Mth.clamp(1.0F - (fading + partial) / Math.max(1, motion.fadeOut), 0.0F, 1.0F) : 1.0F;
        float share = Math.min(in, Math.min(out, gone));
        return share * share * (3.0F - 2.0F * share);
    }

    @Override
    public void setupAnim(float partial) {}

    @Override
    public FirstPersonMode getFirstPersonMode(float partial) {
        if (firstPerson != null) {
            return firstPerson.isActive() ? firstPerson.getFirstPersonMode(partial) : FirstPersonMode.NONE;
        }
        return motion.arms && age <= motion.ticks ? FirstPersonMode.THIRD_PERSON_MODEL : FirstPersonMode.NONE;
    }

    @Override
    public FirstPersonConfiguration getFirstPersonConfiguration(float partial) {
        if (firstPerson != null) {
            return BOTH_ARMS;
        }
        boolean right = seen(Motion.RIGHT_ARM, time(partial), partial).shown(),
                left = seen(Motion.LEFT_ARM, time(partial), partial).shown();
        return new FirstPersonConfiguration(right, left, right, left);
    }

    @Override
    public Vec3f get3DTransform(String name, TransformType type, float partial, Vec3f below) {
        if (firstPerson != null && FirstPersonMode.isFirstPersonPass()) {
            return firstPerson.isActive() ? firstPerson.get3DTransform(name, type, partial, below) : below;
        }
        Integer part = Motion.part(name);
        if (before != null && age < motion.fadeIn) {
            below = before.get3DTransform(name, type, 0.0F, below);
        }
        if (part != null
                && type == TransformType.SCALE
                && part == (about ? Motion.LEFT_ITEM : Motion.RIGHT_ITEM)
                && (wantsBow() || motion.cue("bare", time(partial), 0.0F) > 0.5F)) {
            return Vec3f.ZERO;
        }
        if (part != null && type == TransformType.SCALE && isItem(part) && FirstPersonMode.isFirstPersonPass()) {
            float size = near(part);
            return new Vec3f(size, size, size);
        }
        if (part == null || type != TransformType.POSITION && type != TransformType.ROTATION) {
            return below;
        }
        float weight = weight(partial);
        if (weight <= 0.0F) {
            return below;
        }
        if (isItem(part)) {
            return item(part, type, partial, weight, below);
        }
        boolean leg = part == Motion.RIGHT_LEG || part == Motion.LEFT_LEG, seated = seated();
        if (leg && seated) {
            return below;
        }
        if (leg && !motion.planted) {
            weight *= 1.0F
                    - (float) Mth.smoothstep(Mth.clamp(player.walkAnimation.speed(partial) * 2.2F - 0.25F, 0.0F, 1.0F));
        }
        boolean place = type == TransformType.POSITION;
        if (place ? !motion.moves(own(part)) && !(seated && motion.turns(Motion.TORSO)) : !motion.turns(own(part))) {
            return below;
        }
        float at = time(partial);
        boolean own = FirstPersonMode.isFirstPersonPass();
        if (place) {
            Vector3f to = placeOf(part, at, partial, own);
            return new Vec3f(
                    Mth.lerp(weight, below.getX(), to.x),
                    Mth.lerp(weight, below.getY(), to.y),
                    Mth.lerp(weight, below.getZ(), to.z));
        }
        Quaternionf to = turnOf(part, at, partial, own);
        if (weight < 1.0F) {
            to = new Quaternionf()
                    .rotationZYX(below.getZ(), below.getY(), below.getX())
                    .slerp(to, weight);
        }
        Vector3f angles = HoldPoses.angles(to);
        return new Vec3f(angles.x, angles.y, angles.z);
    }

    private int own(int part) {
        return about ? TURNED_ABOUT[part] : part;
    }

    private float tilt(float at, float partial) {
        return player.getViewXRot(partial) * Mth.DEG_TO_RAD * motion.cue("aim", at, 0.0F);
    }

    private static boolean isItem(int part) {
        return part == Motion.RIGHT_ITEM || part == Motion.LEFT_ITEM;
    }

    private float near(int item) {
        int hand = item == Motion.RIGHT_ITEM ? 0 : 1;
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(held(item), player.level(), player, 0);
        if (model != measured[hand]) {
            measured[hand] = model;
            float others = size(model, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND),
                    own = size(model, ItemDisplayContext.FIRST_PERSON_RIGHT_HAND);
            near[hand] = others <= 0.0F ? 1.0F : Mth.clamp(own / others, 0.70F, 1.0F);
        }
        return near[hand];
    }

    private static float size(BakedModel model, ItemDisplayContext where) {
        PoseStack pose = new PoseStack();
        model.applyTransform(where, pose, false);
        return pose.last().pose().getScale(new Vector3f()).y;
    }

    private ItemStack held(int item) {
        return (item == Motion.RIGHT_ITEM) != about ? player.getMainHandItem() : player.getOffhandItem();
    }

    private static boolean isArm(int part) {
        return part == Motion.RIGHT_ARM || part == Motion.LEFT_ARM;
    }

    private Vector3f placeOf(int part, float at, float partial, boolean own) {
        if (own && isArm(part)) {
            return new Vector3f(seen(part, at, partial).place());
        }
        Vector3f out = rawPlace(part, at);
        if (isArm(part)) {
            float tilt = tilt(at, partial);
            if (tilt != 0.0F) {
                out.sub(SHOULDERS).rotateX(tilt).add(SHOULDERS);
            }
        }
        return seated() ? out.sub(left(at)).rotateY(twist(partial)) : out;
    }

    private Quaternionf turnOf(int part, float at, float partial, boolean own) {
        if (own && isArm(part)) {
            return new Quaternionf(seen(part, at, partial).turn());
        }
        Quaternionf out = rawTurn(part, at);
        if (isArm(part)) {
            float tilt = tilt(at, partial);
            if (tilt != 0.0F) {
                out.premul(new Quaternionf().rotationX(tilt));
            }
        }
        return seated() ? out.premul(new Quaternionf().rotationY(twist(partial))) : out;
    }

    private boolean seated() {
        return Float.isNaN(fixed) && player.isPassenger() && player.getVehicle().shouldRiderSit();
    }

    private Vector3f left(float at) {
        Vector3f hips = new Vector3f(0.0F, HIPS, 0.0F);
        rawTurn(Motion.TORSO, at).transform(hips);
        return hips.add(rawPlace(Motion.TORSO, at)).sub(0.0F, HIPS, 0.0F);
    }

    private float twist(float partial) {
        return motion.turns(Motion.TORSO) ? Mth.wrapDegrees(head(partial) - facing(partial)) * Mth.DEG_TO_RAD : 0.0F;
    }

    float follows(float partial) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!Float.isNaN(fixed) || player != minecraft.player || minecraft.getCameraEntity() != player) {
            return 0.0F;
        }
        return minecraft.options.getCameraType().isFirstPerson() && motion.arms && firstPerson == null
                ? 1.0F
                : weight(partial);
    }

    private float head(float partial) {
        return OwnFigure.turned(
                player, Mth.rotLerp(partial, player.yHeadRotO, player.yHeadRot), follows(partial), partial);
    }

    private float facing(float partial) {
        if (!player.isPassenger() || !(player.getVehicle() instanceof LivingEntity mount) || !mount.shouldRiderSit()) {
            return OwnFigure.turned(
                    player, Mth.rotLerp(partial, player.yBodyRotO, player.yBodyRot), follows(partial), partial);
        }
        float head = head(partial);
        float off =
                Mth.clamp(Mth.wrapDegrees(head - Mth.rotLerp(partial, mount.yBodyRotO, mount.yBodyRot)), -85.0F, 85.0F);
        return head - off + (off * off > 2500.0F ? off * 0.2F : 0.0F);
    }

    private Vector3f rawPlace(int part, float at) {
        if (!motion.moves(own(part))) {
            return isArm(part) ? new Vector3f(part == Motion.RIGHT_ARM ? -5.0F : 5.0F, 2.0F, 0.0F) : new Vector3f();
        }
        Vector3f out = motion.place(own(part), at, new Vector3f());
        if (about) {
            out.x = -out.x;
        }
        return out;
    }

    public float spin(float partial) {
        float at = time(partial) - CLOTH_LAGS;
        return at < 1.0F ? 0.0F : Mth.wrapDegrees(heading(at + 1.0F) - heading(at - 1.0F)) * 0.5F * weight(partial);
    }

    private float heading(float at) {
        Vector3f ahead = rawTurn(Motion.TORSO, Math.min(at, motion.ticks)).transform(new Vector3f(0.0F, 0.0F, -1.0F));
        return (float) Math.toDegrees(Math.atan2(ahead.x, -ahead.z));
    }

    private Quaternionf rawTurn(int part, float at) {
        if (!motion.turns(own(part))) {
            return new Quaternionf();
        }
        Quaternionf out = motion.turn(own(part), at, new Quaternionf());
        if (about) {
            out.set(out.x, -out.y, -out.z, out.w);
        }
        return out;
    }

    private record Seen(Vector3f place, Quaternionf turn, boolean shown) {}

    // An arm that starts right beside the camera would fill the picture. In first person the hand keeps its course
    // but stays farther away, and the arm comes in from the lower corner.
    private Seen seen(int part, float at, float partial) {
        float side = part == Motion.RIGHT_ARM ? 1.0F : -1.0F;
        Quaternionf turn = rawTurn(part, at);
        Vector3f fist = rawPlace(part, at).add(turn.transform(new Vector3f(-side, ARM, 0.0F))),
                along = turn.transform(new Vector3f(0.0F, 1.0F, 0.0F));
        float right = -fist.x, up = EYE.y - fist.y, ahead = -fist.z, high = Math.max(0.0F, -along.y);
        float far = Math.max(ahead * 1.15F + 5.5F, 10.5F),
                wide = right * 1.1F + side * 2.0F - along.x * Math.max(0.0F, 6.0F - ahead) * 1.1F,
                tall = up * 1.05F - 0.8F + 9.0F * high * high;
        float busy = (float) Mth.smoothstep(Mth.clamp((0.966F - along.y) / 0.147F, 0.0F, 1.0F));
        tall = Math.max(tall, Mth.lerp(busy, -30.0F, -0.62F * far));
        float raised = (float) Mth.smoothstep(Mth.clamp((tall / far - 0.30F) / 0.35F, 0.0F, 1.0F));
        float back =
                room < 0.0F ? 1.0F : Mth.clamp(Math.max(Mth.lerp(partial, roomBefore, room), 10.5F) / far, 0.0F, 1.0F);
        Vector3f hand = new Vector3f(-wide * back, EYE.y - tall * back, -far * back);
        Vector3f from = new Vector3f(
                -side * (11.0F + 0.6F * Math.max(0.0F, tall) + 26.0F * raised),
                EYE.y + Mth.lerp(raised, 16.0F, -0.45F * tall),
                -1.0F);
        Vector3f way = new Vector3f(hand).sub(from).normalize(),
                end = new Vector3f(way).mul(-ARM - 4.0F).add(hand);
        Quaternionf seen = new Quaternionf().rotationTo(new Vector3f(0.0F, 1.0F, 0.0F), way);
        Vector3f place = hand.sub(seen.transform(new Vector3f(-side, ARM, 0.0F)));
        float pitch = player.getViewXRot(partial) * Mth.DEG_TO_RAD;
        place.sub(EYE).rotateX(pitch).add(EYE);
        boolean across = tall > far * 0.22F && wide * side < 0.0F;
        across |= -end.x * side < 0.2F * end.z && EYE.y - end.y > end.z;
        return new Seen(place, seen.premul(new Quaternionf().rotationX(pitch)), tall < far * 0.98F && !across);
    }

    // Turns about the middle of the fist, not the corner the item hangs on.
    private Vec3f item(int part, TransformType type, float partial, float weight, Vec3f below) {
        if (!motion.turns(own(part))) {
            return below;
        }
        Quaternionf turn = heldTurn(part, time(partial), partial, FirstPersonMode.isFirstPersonPass());
        if (weight < 1.0F) {
            turn = new Quaternionf()
                    .rotationZYX(below.getZ(), below.getY(), below.getX())
                    .slerp(turn, weight);
        }
        if (type == TransformType.ROTATION) {
            Vector3f angles = HoldPoses.angles(turn);
            return new Vec3f(angles.x, angles.y, angles.z);
        }
        float size = FirstPersonMode.isFirstPersonPass() ? near(part) : 1.0F;
        Vector3f move = new Vector3f(FIST)
                .div(size)
                .sub(turn.transform(new Vector3f(FIST)))
                .mul(16.0F);
        return new Vec3f(move.x, move.y, move.z);
    }

    private Quaternionf heldTurn(int part, float at, float partial, boolean own) {
        if (!motion.turns(own(part))) {
            return new Quaternionf();
        }
        return new Quaternionf(HELD)
                .conjugate()
                .mul(inArm(part, at, partial, own))
                .mul(HELD)
                .rotateX(-lean(part));
    }

    private float lean(int part) {
        return held(part).getItem() instanceof PathkindledWeapon weapon
                        && (weapon.family().isStaff())
                ? STAFF_LEAN
                : 0.0F;
    }

    private Quaternionf inArm(int item, float at, float partial, boolean own) {
        Quaternionf turn = rawTurn(item, at);
        if (own) {
            int arm = item == Motion.RIGHT_ITEM ? Motion.RIGHT_ARM : Motion.LEFT_ARM;
            Quaternionf pitch = new Quaternionf().rotationX(player.getViewXRot(partial) * Mth.DEG_TO_RAD),
                    whole = rawTurn(arm, at).mul(turn);
            if (lean(item) > 0.0F) {
                float up = Math.max(0.0F, -whole.transform(new Vector3f(0.0F, 0.0F, -1.0F)).y);
                whole.premul(new Quaternionf().rotationX(OWN_LEAN * up));
            }
            return seen(arm, at, partial)
                    .turn()
                    .conjugate(new Quaternionf())
                    .mul(pitch)
                    .mul(whole);
        }
        return turn;
    }

    public float cue(String name, float otherwise) {
        return motion.cue(name, time(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true)), otherwise);
    }

    public boolean wantsBow() {
        return motion.has("draw") && !(player.getMainHandItem().getItem() instanceof WarBowItem) && age <= motion.ticks;
    }

    public void holdItem(PoseStack pose, boolean right, float partial) {
        Quaternionf turn = heldTurn(
                right ? Motion.RIGHT_ITEM : Motion.LEFT_ITEM,
                time(partial),
                partial,
                FirstPersonMode.isFirstPersonPass());
        Vector3f move = new Vector3f(FIST).sub(turn.transform(new Vector3f(FIST)));
        pose.translate(move.x, move.y, move.z);
        pose.mulPose(turn);
    }

    public Vec3 alongWeapon(boolean mainHand, float at, float length, float partial) {
        boolean right = mainHand != about;
        int arm = right ? Motion.RIGHT_ARM : Motion.LEFT_ARM, item = right ? Motion.RIGHT_ITEM : Motion.LEFT_ITEM;
        boolean own = Minecraft.getInstance().options.getCameraType().isFirstPerson()
                && Minecraft.getInstance().getCameraEntity() == player
                && motion.arms;
        Quaternionf turn = turnOf(arm, at, partial, own);
        Vector3f point =
                placeOf(arm, at, partial, own).add(turn.transform(new Vector3f(right ? -1.0F : 1.0F, 8.2F, 0.0F)));
        Quaternionf held = inArm(item, at, partial, own);
        point.add(turn.transform(held.transform(new Vector3f(0.0F, 0.0F, own ? -length * near(item) : -length))));
        return toWorld(point, partial);
    }

    public Vec3 toWorld(Vector3f point, float partial) {
        float yaw = facing(partial), scale = 0.9375F * player.getScale();
        Vector3f out = new Vector3f(-point.x / 16.0F, 1.501F - point.y / 16.0F, point.z / 16.0F)
                .mul(scale)
                .rotateY((180.0F - yaw) * Mth.DEG_TO_RAD);
        return player.getPosition(partial).add(out.x, out.y, out.z);
    }
}
