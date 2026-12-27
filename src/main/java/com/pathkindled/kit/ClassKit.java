package com.pathkindled.kit;

import com.pathkindled.Pathkindled;
import com.pathkindled.character.CharacterAttachments;
import com.pathkindled.character.CharacterClass;
import com.pathkindled.combat.Casts;
import com.pathkindled.combat.CombatHit;
import com.pathkindled.combat.CombatModifier;
import com.pathkindled.combat.CombatModifiers;
import com.pathkindled.combat.Healing;
import com.pathkindled.combat.Targeting;
import com.pathkindled.skill.Abilities;
import com.pathkindled.skill.Owned;
import com.pathkindled.skill.SkillFacts;
import com.pathkindled.skill.Skills;
import com.pathkindled.summon.Helper;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class ClassKit {
    private static final Map<CharacterClass, ClassKit> KITS = new EnumMap<>(CharacterClass.class);

    final CharacterClass characterClass;
    final Flavor flavor;
    private final Map<String, AbilitySpec> abilities = new LinkedHashMap<>();
    private final Map<String, Passive> passives = new LinkedHashMap<>();
    private final Map<String, AbilitySpec> improved = new LinkedHashMap<>();
    private final Map<String, Consumer<SkillFacts.Sheet>> special = new LinkedHashMap<>();

    public ClassKit(CharacterClass characterClass, Flavor flavor) {
        this.characterClass = characterClass;
        this.name = characterClass.id();
        this.flavor = flavor;
    }

    private final String name;
    private Consumer<Cast> prepares = cast -> {};
    private BiPredicate<Player, String> owns = (player, node) -> Skills.rank(player, id(node)) > 0;

    ClassKit(String name, Flavor flavor) {
        this.characterClass = null;
        this.name = name;
        this.flavor = flavor;
    }

    public static Optional<ClassKit> of(CharacterClass characterClass) {
        return Optional.ofNullable(KITS.get(characterClass));
    }

    public static List<ClassKit> all() {
        return List.copyOf(KITS.values());
    }

    public String name() {
        return name;
    }

    public CharacterClass characterClass() {
        return characterClass;
    }

    public Flavor flavor() {
        return flavor;
    }

    public Map<String, AbilitySpec> abilities() {
        return abilities;
    }

    public Map<String, Passive> passives() {
        return passives;
    }

    public Map<String, Consumer<SkillFacts.Sheet>> special() {
        return special;
    }

    public ResourceLocation id(String node) {
        return Pathkindled.id(name + "/" + node);
    }

    public Owned ownedBy(Player player) {
        return node -> owns.test(player, node);
    }

    public AbilitySpec ability(String node, Flavor flavor, double mana, double cooldownSeconds) {
        AbilitySpec spec = new AbilitySpec(node, flavor, (float) mana, cooldownSeconds);
        abilities.put(node, spec);
        return spec;
    }

    public Passive passive(String node, Passive.Trigger trigger) {
        String name = node;
        for (int part = 2; passives.containsKey(name); part++) {
            name = node + "#" + part;
        }
        Passive passive = new Passive(node, name, trigger);
        passives.put(name, passive);
        return passive;
    }

    public List<Passive> parts(String node) {
        return passives.values().stream()
                .filter(passive -> passive.node.equals(node))
                .toList();
    }

    public void prepares(Consumer<Cast> what) {
        prepares = what;
    }

    public void special(String node, Consumer<SkillFacts.Sheet> facts) {
        special.put(node, facts);
    }

    public Cast cast(String ability, Player player, LivingEntity target) {
        return new Cast(this, abilities.get(ability), player, target);
    }

    public List<String> nodes() {
        List<String> nodes = new ArrayList<>(abilities.keySet());
        nodes.addAll(improved.keySet());
        passives.values().stream().map(Passive::node).distinct().forEach(nodes::add);
        special.keySet().stream().filter(node -> !nodes.contains(node)).forEach(nodes::add);
        return nodes;
    }

    public void register() {
        KITS.put(characterClass, this);
        abilities.values().forEach(spec -> {
            spec.upgrades.keySet().forEach(node -> improved.put(node, spec));
            Abilities.register(id(spec.node), new Executor(spec));
        });
        passives.values().forEach(passive -> {
            if (passive.trigger.isHit()) {
                CombatModifiers.register(id(passive.node), new HitPassive(passive));
            }
        });
        SkillFacts.register(characterClass, this::describe);
    }

    void registerWorn(BiPredicate<Player, String> wears) {
        owns = wears;
        passives.values().stream()
                .filter(passive -> passive.trigger.isHit())
                .forEach(passive -> CombatModifiers.registerWorn(
                        player -> wears.test(player, passive.node), new HitPassive(passive)));
    }

    private void describe(String node, SkillFacts.Sheet sheet) {
        AbilitySpec spec = abilities.get(node);
        if (spec != null) {
            spec.describe(sheet, sheet.owned());
        } else if (improved.containsKey(node)) {
            improved.get(node).describe(node, sheet, sheet.owned());
        } else {
            parts(node).forEach(passive -> passive.describe(sheet, flavor));
        }
        if (special.containsKey(node)) {
            special.get(node).accept(sheet);
        }
    }

    void trigger(Passive.Trigger trigger, Player player, LivingEntity other, float amount, Helper helper) {
        KitState state = player.getData(CharacterAttachments.KIT);
        for (Passive passive : passives.values()) {
            if (passive.trigger == trigger && passive.hasAfter() && owns.test(player, passive.node)) {
                Passive.Moment moment = new Passive.Moment(player, state, null, other, amount, helper);
                if (passive.passes(moment)) {
                    passive.after(this, moment);
                }
            }
        }
    }

    double hurt(Player player, LivingEntity attacker, float amount) {
        KitState state = player.getData(CharacterAttachments.KIT);
        double less = 0.0;
        for (Passive passive : passives.values()) {
            if (passive.trigger == Passive.Trigger.HURT && owns.test(player, passive.node)) {
                Passive.Moment moment = new Passive.Moment(player, state, null, attacker, amount, null);
                if (passive.passes(moment)) {
                    less += passive.less();
                    passive.after(this, moment);
                }
            }
        }
        return less;
    }

    private final class HitPassive implements CombatModifier {
        private final Passive passive;

        HitPassive(Passive passive) {
            this.passive = passive;
        }

        private boolean concerns(CombatHit hit) {
            return passive.trigger == Passive.Trigger.ANY_HIT
                    || (passive.trigger == Passive.Trigger.BASIC) == hit.basic();
        }

        private Passive.Moment moment(CombatHit hit) {
            return new Passive.Moment(
                    hit.attacker(),
                    hit.attacker().getData(CharacterAttachments.KIT),
                    hit,
                    hit.target(),
                    hit.damage(),
                    null);
        }

        private String decided(CombatHit hit) {
            return "decided/" + passive.name + "/" + hit.target().getUUID();
        }

        @Override
        public void modifyDamage(CombatHit hit, int rank) {
            if (passive.hasBefore() && concerns(hit)) {
                Passive.Moment moment = moment(hit);
                if (passive.passes(moment)) {
                    passive.before(hit, moment);
                    moment.state().start(decided(hit), moment.now(), 1);
                }
            }
        }

        @Override
        public void afterHit(CombatHit hit, int rank) {
            if (!passive.hasAfter() || !concerns(hit)) {
                return;
            }
            Passive.Moment moment = moment(hit);
            boolean acts =
                    passive.hasBefore() ? moment.state().active(decided(hit), moment.now()) : passive.passes(moment);
            moment.state().end(decided(hit));
            if (acts) {
                passive.after(ClassKit.this, moment);
            }
        }
    }

    private final class Executor implements Abilities.Executor {
        private final AbilitySpec spec;

        Executor(AbilitySpec spec) {
            this.spec = spec;
        }

        @Override
        public float resourceCost(Player player) {
            return spec.mana;
        }

        @Override
        public int cooldownTicks(Player player) {
            return spec.cooldownTicks;
        }

        @Override
        public boolean instead(Player player) {
            return spec.instead.test(player);
        }

        @Override
        public boolean execute(Player player) {
            LivingEntity target = null;
            if (spec.aim != AbilitySpec.Aim.NONE) {
                float range = (float) spec.value(Param.RANGE, ownedBy(player));
                target = (spec.aim == AbilitySpec.Aim.ENEMY
                                ? Targeting.enemyInSight(player, range)
                                : Targeting.inSight(player, range, Healing::canReceive))
                        .orElse(null);
                if (target == null && spec.aim == AbilitySpec.Aim.PLAYER) {
                    target = player;
                }
                if (target == null) {
                    return false;
                }
            }
            Cast cast = new Cast(ClassKit.this, spec, player, target);
            prepares.accept(cast);
            if (spec.animation != null) {
                Vfx.animate(player, spec.animation);
            }
            spec.start.accept(cast);
            Casts.schedule(player, spec.windup, caster -> spec.action.accept(cast));
            return true;
        }
    }
}
