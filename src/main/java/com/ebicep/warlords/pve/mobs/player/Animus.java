package com.ebicep.warlords.pve.mobs.player;

import com.ebicep.warlords.abilities.JudgementStrike;
import com.ebicep.warlords.abilities.internal.Value;
import com.ebicep.warlords.game.option.pve.PveOption;
import com.ebicep.warlords.player.ingame.WarlordsEntity;
import com.ebicep.warlords.player.ingame.motionsystem.MotionModifierBuilder;
import com.ebicep.warlords.player.ingame.motionsystem.speed.BaseToWalkingSpeedValueModifier;
import com.ebicep.warlords.pve.mobs.AbstractMob;
import com.ebicep.warlords.pve.mobs.Mob;
import com.ebicep.warlords.pve.mobs.flags.NoTarget;
import com.ebicep.warlords.pve.mobs.flags.NoTargetAbilities;
import com.ebicep.warlords.pve.mobs.flags.Untargetable;
import com.ebicep.warlords.pve.mobs.tiers.PlayerMob;
import com.ebicep.warlords.util.warlords.Utils;
import net.citizensnpcs.trait.SkinTrait;
import org.bukkit.Location;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class Animus extends AbstractMob implements PlayerMob, Untargetable, NoTarget, NoTargetAbilities {

    @Nullable
    private WarlordsEntity owner;
    @Nullable
    private WarlordsEntity inherited;

    public Animus(Location spawnLocation) {
        super(spawnLocation);
    }

    public Animus(Location spawnLocation, WarlordsEntity owner, WarlordsEntity inherited) {
        super(spawnLocation, owner.getName() + "'s Animus", (int) inherited.getMaxHealth() / 2);
        this.owner = owner;
        this.inherited = inherited;
        this.equipment = new Utils.SimpleEntityEquipment(
                owner.getHelmet(),
                owner.getChestplate(),
                owner.getLeggings(),
                owner.getBoots(),
                owner.getWeaponItem()
        );
    }

    @Override
    public Mob getMobRegistry() {
        return Mob.ANIMUS;
    }

    @Override
    public void onNPCCreate() {
        super.onNPCCreate();
        if (owner != null) {
            SkinTrait skinTrait = npc.getOrAddTrait(SkinTrait.class);
            skinTrait.setSkinName(owner.getName());
        }
    }

    @Override
    public void onSpawn(PveOption option) {
        super.onSpawn(option);
        if (owner == null) {
            return;
        }
        // remove other animus
        List<AbstractMob> toDespawn = new ArrayList<>();
        for (AbstractMob mob : option.getMobs()) {
            if (mob instanceof Animus animus && Objects.equals(animus.getOwner(), owner)) {
                toDespawn.add(mob);
            }
        }
        toDespawn.forEach(option::despawnMob);

        if (warlordsNPC == null || warlordsNPC.isDead()) {
            return;
        }

        // match the owner's speed
        warlordsNPC.getSpeed().addModifier(new MotionModifierBuilder()
                .setFrom(warlordsNPC)
                .setName("BASE")
                .setModifier(13)
                .setDuration(-1)
                .addAddons(new BaseToWalkingSpeedValueModifier(owner.getSpeed().getLastValue())) //TODO test speed
                .build()
        );

        // copy strike stats
        for (JudgementStrike judgementStrike : owner.getAbilitiesMatching(JudgementStrike.class)) {
            JudgementStrike ability = new JudgementStrike();
            ability.init(ability.getBuilder());
            ability.getCooldown().setBaseValue(2);
            ability.setSpeedOnCrit(judgementStrike.getSpeedOnCrit());
            ability.setSpeedOnCritDuration(judgementStrike.getSpeedOnCritDuration());
            ability.setStrikeCritInterval(judgementStrike.getStrikeCritInterval());
            Value.RangedValueCritable oldStrikeDamage = judgementStrike.getDamageValues().getStrikeDamage();
            Value.RangedValueCritable newStrikeDamage = ability.getDamageValues().getStrikeDamage();
            newStrikeDamage.min().setBaseValue(oldStrikeDamage.getMinValue());
            newStrikeDamage.max().setBaseValue(oldStrikeDamage.getMaxValue());
            newStrikeDamage.critChance().setBaseValue(oldStrikeDamage.getCritChanceValue());
            newStrikeDamage.critMultiplier().setBaseValue(oldStrikeDamage.getCritMultiplierValue());
            ability.getHealValues().getStrikeHealing().value().setBaseValue(judgementStrike.getHealValues().getStrikeHealing().value().getBaseValue());
            ability.setInPve(judgementStrike.isInPve());
            ability.setPveMasterUpgrade(judgementStrike.isPveMasterUpgrade());
            ability.setPveMasterUpgrade2(judgementStrike.isPveMasterUpgrade2());
            addAbility(ability);
            break;
        }
    }

    @Nullable
    public WarlordsEntity getOwner() {
        return owner;
    }
}
