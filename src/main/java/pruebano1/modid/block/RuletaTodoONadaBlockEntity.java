package pruebano1.modid.block;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.jetbrains.annotations.Nullable;
import pruebano1.modid.ModBlockEntities;
import pruebano1.modid.ModItem;
import pruebano1.modid.ModSounds;
import pruebano1.modid.network.RuletaActionPayload;
import pruebano1.modid.network.RuletaOpenPayload;
import pruebano1.modid.world.DungeonProgressionState;
import pruebano1.modid.world.LupaAnalysisHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class RuletaTodoONadaBlockEntity extends BlockEntity {

    public static final int MODE_SOLO = 0;
    public static final int MODE_PVP = 1;

    private static final int[] TONY_COIN_PRESETS = {1, 2, 4, 8, 16};
    private static final int[] SCARLET_PRESETS = {6, 12, 18, 24, 48};
    private static final int[] DIAMOND_PRESETS = {8, 16, 24, 32, 64};
    /** Probabilidad real (%) de que gane el jugador en Doble o Nada (la casa gana 60%, aunque la UI diga 50%). */
    private static final int SOLO_PLAYER_WIN_CHANCE = 40;

    public static int[] getBetPresets(int currencyIdx) {
        return switch (Math.floorMod(currencyIdx, 3)) {
            case 1 -> SCARLET_PRESETS;
            case 2 -> DIAMOND_PRESETS;
            default -> TONY_COIN_PRESETS;
        };
    }

    public static int getUnitsPerTonyCoin(int currencyIdx) {
        return switch (Math.floorMod(currencyIdx, 3)) {
            case 1 -> 6;
            case 2 -> 8;
            default -> 1;
        };
    }

    public static int getMaxSoloPot(int currencyIdx) {
        return switch (Math.floorMod(currencyIdx, 3)) {
            case 1 -> 1536;
            case 2 -> 2048;
            default -> 512;
        };
    }

    private static int presetIndexOf(int currencyIdx, int amount) {
        int[] presets = getBetPresets(currencyIdx);
        for (int i = 0; i < presets.length; i++) {
            if (presets[i] == amount) {
                return i;
            }
        }
        return 1;
    }

    public record PvpParticipant(UUID uuid, String name, int amount) {
    }

    private int mode = MODE_SOLO;
    private int currencyIndex = 0;
    private int betAmount = 2;

    private boolean soloActive = false;
    @Nullable
    private UUID soloOwnerUuid = null;
    private String soloOwnerName = "";
    private int soloPot = 0;
    private int soloStreak = 0;
    private int soloIdleTicks = 0;

    private final List<PvpParticipant> pvpParticipants = new ArrayList<>();

    private boolean spinning = false;
    private int spinMode = 0;
    private int spinTicksLeft = 0;
    private float wheelAngle = 0.0F;
    private float prevWheelAngle = 0.0F;
    private float spinVelocity = 0.0F;
    private String lastResultText = "Elige moneda y monto para comenzar";

    public RuletaTodoONadaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RULETA_TODO_O_NADA, pos, state);
    }

    public static Item getCurrencyItem(int idx) {
        return switch (idx) {
            case 1 -> ModItem.SCARLET_INGOT;
            case 2 -> Items.DIAMOND;
            default -> ModItem.TONY_COIN;
        };
    }

    public int getCurrencyIndex() {
        return this.currencyIndex;
    }

    public boolean isSpinningOrMoving() {
        return this.spinning || this.spinVelocity > 0.2F;
    }

    public static String getCurrencyLabel(int idx) {
        return switch (idx) {
            case 1 -> "Lingotes de Escarlata";
            case 2 -> "Diamantes";
            default -> "Tony Coins";
        };
    }

    public float getInterpolatedWheelAngle(float tickDelta) {
        float diff = this.wheelAngle - this.prevWheelAngle;
        if (diff < -180.0F) {
            diff += 360.0F;
        } else if (diff > 180.0F) {
            diff -= 360.0F;
        }
        return this.prevWheelAngle + diff * tickDelta;
    }

    public void clientTick() {
        if (!this.spinning && this.spinVelocity <= 0.2F) {
            this.spinVelocity = 0.0F;
            this.prevWheelAngle = this.wheelAngle;
            return;
        }
        this.prevWheelAngle = this.wheelAngle;
        float step = this.spinning ? Math.max(8.0F, this.spinVelocity) : this.spinVelocity;
        this.wheelAngle = (this.wheelAngle + step) % 360.0F;
        this.spinVelocity *= 0.94F;
    }

    public void serverTick(ServerWorld world) {
        if (!this.spinning && !this.soloActive) {
            return;
        }
        this.prevWheelAngle = this.wheelAngle;
        if (this.spinning) {
            this.wheelAngle = (this.wheelAngle + this.spinVelocity) % 360.0F;
            this.spinVelocity = Math.max(4.5F, this.spinVelocity * 0.955F);

            if (this.spinTicksLeft % 5 == 0) {
                world.playSound(
                        null, this.pos,
                        ModSounds.RULETA_SPIN, SoundCategory.BLOCKS,
                        0.65F, 0.95F + (this.spinTicksLeft * 0.008F)
                );
            }

            this.spinTicksLeft--;
            if (this.spinTicksLeft <= 0) {
                this.spinning = false;
                this.spinVelocity = 0.0F;
                if (this.spinMode == 1) {
                    finishSoloSpin(world);
                } else if (this.spinMode == 2) {
                    finishPvpSpin(world);
                }
                this.spinMode = 0;
                syncBlockAndViewers(world);
            } else if (this.spinTicksLeft % 4 == 0) {
                broadcastViewerState(world, false);
            }
            return;
        }

        if (this.soloActive) {
            this.soloIdleTicks++;
            if (this.soloIdleTicks >= 1800) {
                cashOutSoloToOwner(world, true);
                syncBlockAndViewers(world);
            }
        }
    }

    public RuletaOpenPayload buildOpenPayload(boolean openScreen) {
        List<RuletaOpenPayload.PotEntry> pvpList = new ArrayList<>(this.pvpParticipants.size());
        for (PvpParticipant p : this.pvpParticipants) {
            pvpList.add(new RuletaOpenPayload.PotEntry(p.name(), p.amount()));
        }
        return new RuletaOpenPayload(
                this.pos,
                openScreen,
                this.mode,
                this.currencyIndex,
                this.betAmount,
                this.soloPot,
                this.soloStreak,
                this.soloOwnerName,
                this.soloActive,
                pvpList,
                this.spinning,
                this.spinTicksLeft,
                this.lastResultText
        );
    }

    public void handleAction(ServerWorld world, ServerPlayerEntity player, RuletaActionPayload payload) {
        this.soloIdleTicks = 0;
        switch (payload.action()) {
            case RuletaActionPayload.ACTION_SET_MODE -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    player.sendMessage(Text.literal("Termina la jugada actual antes de cambiar de modo").formatted(Formatting.RED), true);
                    return;
                }
                this.mode = (payload.param() == MODE_PVP) ? MODE_PVP : MODE_SOLO;
                this.lastResultText = this.mode == MODE_PVP
                        ? "Modo Bote entre MoMos listo para recibir apuestas"
                        : "Modo Doble o Nada listo";
            }
            case RuletaActionPayload.ACTION_SET_CURRENCY -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    return;
                }
                int prevSlot = presetIndexOf(this.currencyIndex, this.betAmount);
                this.currencyIndex = Math.floorMod(payload.param(), 3);
                this.betAmount = getBetPresets(this.currencyIndex)[prevSlot];
            }
            case RuletaActionPayload.ACTION_SET_BET -> {
                if (this.spinning || this.soloActive || !this.pvpParticipants.isEmpty()) {
                    return;
                }
                int[] presets = getBetPresets(this.currencyIndex);
                int idx = Math.clamp(payload.param(), 0, presets.length - 1);
                this.betAmount = presets[idx];
            }
            case RuletaActionPayload.ACTION_SOLO_BET_OR_DOUBLE -> handleSoloBetOrDouble(world, player);
            case RuletaActionPayload.ACTION_SOLO_CASH_OUT -> {
                if (this.spinning || !this.soloActive) {
                    return;
                }
                if (this.soloOwnerUuid == null || !this.soloOwnerUuid.equals(player.getUuid())) {
                    player.sendMessage(Text.literal("Esta racha pertenece a " + this.soloOwnerName).formatted(Formatting.RED), true);
                    return;
                }
                cashOutSoloToOwner(world, false);
            }
            case RuletaActionPayload.ACTION_PVP_JOIN -> handlePvpJoin(world, player);
            case RuletaActionPayload.ACTION_PVP_SPIN_OR_WITHDRAW -> handlePvpSpinOrWithdraw(world, player);
            default -> {
                return;
            }
        }
        syncBlockAndViewers(world);
    }

    private void handleSoloBetOrDouble(ServerWorld world, ServerPlayerEntity player) {
        if (this.spinning || !this.pvpParticipants.isEmpty()) {
            return;
        }
        this.mode = MODE_SOLO;
        if (!this.soloActive) {
            Item currency = getCurrencyItem(this.currencyIndex);
            if (!consumeCurrency(player, currency, this.betAmount)) {
                player.sendMessage(
                        Text.literal("Necesitas " + this.betAmount + " " + getCurrencyLabel(this.currencyIndex)).formatted(Formatting.RED),
                        true
                );
                return;
            }
            this.soloActive = true;
            this.soloOwnerUuid = player.getUuid();
            this.soloOwnerName = player.getName().getString();
            this.soloPot = this.betAmount;
            this.soloStreak = 0;
            this.spinning = true;
            this.spinMode = 1;
            this.spinTicksLeft = 50;
            this.spinVelocity = 34.0F;
            this.lastResultText = "Girando ruleta por " + (this.soloPot * 2) + " " + getCurrencyLabel(this.currencyIndex);
            world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.1F);
            pruebano1.modid.world.ModAdvancements.recordCasinoBet(player);
        } else {
            if (this.soloOwnerUuid == null || !this.soloOwnerUuid.equals(player.getUuid())) {
                player.sendMessage(Text.literal("Mesa ocupada por la racha de " + this.soloOwnerName).formatted(Formatting.RED), true);
                return;
            }
            if (this.soloPot * 2 > getMaxSoloPot(this.currencyIndex)) {
                player.sendMessage(Text.literal("Alcanzaste el límite máximo de la mesa, cobra tu premio").formatted(Formatting.GOLD), true);
                return;
            }
            this.spinning = true;
            this.spinMode = 1;
            this.spinTicksLeft = 50;
            this.spinVelocity = 36.0F;
            this.lastResultText = "Arriesgando " + this.soloPot + " para ganar " + (this.soloPot * 2);
            world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.25F);
            pruebano1.modid.world.ModAdvancements.recordCasinoBet(player);
        }
    }

    private void finishSoloSpin(ServerWorld world) {
        if (!this.soloActive) {
            return;
        }
        boolean won = world.getRandom().nextInt(100) < SOLO_PLAYER_WIN_CHANCE;
        if (won) {
            this.soloPot *= 2;
            this.soloStreak++;
            this.lastResultText = "Ganaste · Pozo actual: " + this.soloPot + " " + getCurrencyLabel(this.currencyIndex) + " (x" + (1 << Math.min(10, this.soloStreak)) + ")";
            world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.0F, 1.15F);
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, this.pos.getX() + 0.5D, this.pos.getY() + 1.1D, this.pos.getZ() + 0.5D, 14, 0.35D, 0.2D, 0.35D, 0.05D);
        } else {
            String loser = this.soloOwnerName;
            UUID loserUuid = this.soloOwnerUuid;
            this.soloPot = 0;
            this.soloStreak = 0;
            this.soloActive = false;
            this.soloOwnerUuid = null;
            this.soloOwnerName = "";
            this.lastResultText = loser + " perdió el pozo contra la casa";
            world.playSound(null, this.pos, ModSounds.RULETA_LOSE, SoundCategory.BLOCKS, 1.0F, 0.75F);
            world.spawnParticles(ParticleTypes.SMOKE, this.pos.getX() + 0.5D, this.pos.getY() + 1.05D, this.pos.getZ() + 0.5D, 16, 0.3D, 0.2D, 0.3D, 0.04D);
            pruebano1.modid.world.ModAdvancements.recordCasinoLoss(world, loserUuid, null);
        }
    }

    private void cashOutSoloToOwner(ServerWorld world, boolean dueToTimeout) {
        if (!this.soloActive || this.soloPot <= 0) {
            this.soloActive = false;
            this.soloPot = 0;
            this.soloStreak = 0;
            this.soloOwnerUuid = null;
            this.soloOwnerName = "";
            return;
        }
        Item item = getCurrencyItem(this.currencyIndex);
        int payout = this.soloPot;
        int streak = this.soloStreak;
        String ownerName = this.soloOwnerName;
        ServerPlayerEntity owner = this.soloOwnerUuid != null ? world.getServer().getPlayerManager().getPlayer(this.soloOwnerUuid) : null;
        giveCurrency(world, owner, item, payout);
        if (owner != null && streak >= 1 && !dueToTimeout) {
            pruebano1.modid.world.ModAdvancements.grant(owner, "ruleta_winner");
        }
        if (owner != null && streak >= 3 && !dueToTimeout) {
            pruebano1.modid.world.ModAdvancements.grant(owner, "casino_racha_imparable");
        }
        int unit = getUnitsPerTonyCoin(this.currencyIndex);
        if (owner != null && !dueToTimeout && (streak >= 5 || payout >= 256 * unit)) {
            pruebano1.modid.world.ModAdvancements.grant(owner, "casino_racha_leyenda");
        }

        ItemStack bonus = (!dueToTimeout && streak >= 2) ? rollSoloStreakBonus(streak, world.getRandom()) : ItemStack.EMPTY;
        boolean bigBonus = !bonus.isEmpty() && isBigBonusItem(bonus.getItem());
        boolean bigCashOut = !dueToTimeout && (streak >= 3 || payout >= 32 * unit || bigBonus);
        if (bigCashOut) {
            pruebano1.modid.world.ModAdvancements.grantCasinoBigPrize(owner, bonus.isEmpty() ? null : bonus.getItem());
        }
        if (!bonus.isEmpty()) {
            giveCurrency(world, owner, bonus.getItem(), bonus.getCount());
            if (owner != null) {
                String entryId = LupaAnalysisHelper.resolveEntryIdForItem(bonus.getItem());
                if (entryId != null) {
                    DungeonProgressionState.recordNpcDiscoveredForPlayer(owner, entryId);
                }
            }
            boolean totemBonus = isModTotem(bonus.getItem());
            if (!bigCashOut && owner != null) {
                owner.sendMessage(
                        Text.literal("[Ruleta] Bono de racha x" + (1 << Math.min(10, streak)) + ". Premio extra: "
                                        + bonus.getCount() + "x ")
                                .formatted(Formatting.GOLD)
                                .append(bonus.getName().copy().formatted(totemBonus ? Formatting.AQUA : Formatting.WHITE)),
                        false
                );
            }
            if (totemBonus) {
                world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.pos.getX() + 0.5D, this.pos.getY() + 1.35D, this.pos.getZ() + 0.5D,
                        28, 0.4D, 0.4D, 0.4D, 0.12D);
                world.playSound(null, this.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 0.85F, 1.15F);
            }
        }
        if (bigCashOut && world.getServer() != null) {
            int mult = 1 << Math.min(10, streak);
            String playerName = (ownerName != null && !ownerName.isBlank()) ? ownerName : "Un jugador";
            var announcement = Text.literal("[Draftea] ").formatted(Formatting.GOLD)
                    .append(Text.literal(playerName).formatted(Formatting.YELLOW))
                    .append(Text.literal(" sacó un premio grande en la Ruleta de Todo o Nada: ").formatted(Formatting.GOLD))
                    .append(Text.literal(payout + " " + getCurrencyLabel(this.currencyIndex)).formatted(Formatting.WHITE))
                    .append(Text.literal(" (racha x" + mult + ")").formatted(Formatting.GREEN));
            if (!bonus.isEmpty()) {
                announcement.append(Text.literal(" + " + bonus.getCount() + "x ").formatted(Formatting.GOLD))
                        .append(bonus.getName().copy().formatted(isModTotem(bonus.getItem()) ? Formatting.AQUA : Formatting.YELLOW));
            }
            world.getServer().getPlayerManager().broadcast(announcement, false);
        }

        this.soloActive = false;
        this.soloPot = 0;
        this.soloStreak = 0;
        this.soloOwnerUuid = null;
        this.soloOwnerName = "";
        this.lastResultText = dueToTimeout
                ? "Racha cerrada automáticamente · Entregado a " + ownerName
                : ownerName + " cobró " + payout + " " + getCurrencyLabel(this.currencyIndex);

        world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.0F, 1.0F);
        world.spawnParticles(ParticleTypes.FIREWORK, this.pos.getX() + 0.5D, this.pos.getY() + 1.2D, this.pos.getZ() + 0.5D, 18, 0.35D, 0.35D, 0.35D, 0.1D);
    }

    private void handlePvpJoin(ServerWorld world, ServerPlayerEntity player) {
        if (this.spinning || this.soloActive) {
            return;
        }
        this.mode = MODE_PVP;
        for (PvpParticipant existing : this.pvpParticipants) {
            if (existing.uuid().equals(player.getUuid())) {
                player.sendMessage(Text.literal("Ya estás anotado en el bote actual").formatted(Formatting.GRAY), true);
                return;
            }
        }
        if (this.pvpParticipants.size() >= 8) {
            player.sendMessage(Text.literal("El bote llegó al máximo de 8 MoMos").formatted(Formatting.RED), true);
            return;
        }
        Item currency = getCurrencyItem(this.currencyIndex);
        if (!consumeCurrency(player, currency, this.betAmount)) {
            player.sendMessage(
                    Text.literal("Necesitas " + this.betAmount + " " + getCurrencyLabel(this.currencyIndex) + " para entrar").formatted(Formatting.RED),
                    true
            );
            return;
        }
        this.pvpParticipants.add(new PvpParticipant(player.getUuid(), player.getName().getString(), this.betAmount));
        this.lastResultText = player.getName().getString() + " entró al bote (" + this.pvpParticipants.size() + " participantes)";
        world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 0.9F, 1.05F);
        pruebano1.modid.world.ModAdvancements.recordCasinoBet(player);
    }

    private void handlePvpSpinOrWithdraw(ServerWorld world, ServerPlayerEntity player) {
        if (this.mode != MODE_PVP || this.spinning) {
            return;
        }
        if (this.pvpParticipants.size() == 1 && this.pvpParticipants.get(0).uuid().equals(player.getUuid())) {
            PvpParticipant only = this.pvpParticipants.remove(0);
            giveCurrency(world, player, getCurrencyItem(this.currencyIndex), only.amount());
            this.lastResultText = only.name() + " retiró su entrada del bote";
            return;
        }
        boolean isMember = this.pvpParticipants.stream().anyMatch(p -> p.uuid().equals(player.getUuid()));
        if (!isMember) {
            player.sendMessage(Text.literal("Primero entra al bote para poder girar").formatted(Formatting.RED), true);
            return;
        }
        if (this.pvpParticipants.size() < 2) {
            player.sendMessage(Text.literal("Se necesitan al menos 2 MoMos en el bote").formatted(Formatting.YELLOW), true);
            return;
        }
        this.spinning = true;
        this.spinMode = 2;
        this.spinTicksLeft = 60;
        this.spinVelocity = 40.0F;
        this.lastResultText = "Girando ruleta por el bote de " + getTotalPvpPot() + " " + getCurrencyLabel(this.currencyIndex);
        world.playSound(null, this.pos, ModSounds.DRAFTEA_COIN, SoundCategory.BLOCKS, 1.0F, 1.2F);
    }

    private void finishPvpSpin(ServerWorld world) {
        if (this.pvpParticipants.isEmpty()) {
            return;
        }
        int winnerIdx = world.getRandom().nextInt(this.pvpParticipants.size());
        PvpParticipant winner = this.pvpParticipants.get(winnerIdx);
        int totalPot = getTotalPvpPot();
        Item currency = getCurrencyItem(this.currencyIndex);

        ServerPlayerEntity winnerPlayer = world.getServer().getPlayerManager().getPlayer(winner.uuid());
        giveCurrency(world, winnerPlayer, currency, totalPot);
        if (winnerPlayer != null) {
            pruebano1.modid.world.ModAdvancements.grant(winnerPlayer, "ruleta_winner");
            if (this.pvpParticipants.size() >= 2) {
                pruebano1.modid.world.ModAdvancements.grant(winnerPlayer, "casino_ruleta_pvp");
            }
        }

        int participantCount = this.pvpParticipants.size();
        ItemStack pvpBonus = rollPvpBonus(participantCount, world.getRandom());
        if (!pvpBonus.isEmpty()) {
            giveCurrency(world, winnerPlayer, pvpBonus.getItem(), pvpBonus.getCount());
            if (winnerPlayer != null) {
                String entryId = LupaAnalysisHelper.resolveEntryIdForItem(pvpBonus.getItem());
                if (entryId != null) {
                    DungeonProgressionState.recordNpcDiscoveredForPlayer(winnerPlayer, entryId);
                }
            }
            boolean totemBonus = isModTotem(pvpBonus.getItem());
            boolean bigPvpBonus = isBigBonusItem(pvpBonus.getItem());
            if (bigPvpBonus) {
                pruebano1.modid.world.ModAdvancements.grantCasinoBigPrize(winnerPlayer, pvpBonus.getItem());
            }
            if (bigPvpBonus && world.getServer() != null) {
                Text announcement = Text.literal("[Draftea] ").formatted(Formatting.GOLD)
                        .append(Text.literal(winner.name()).formatted(Formatting.YELLOW))
                        .append(Text.literal(" ganó el bote de la Ruleta (" + totalPot + " " + getCurrencyLabel(this.currencyIndex)
                                + ") y sacó un premio grande extra: ").formatted(Formatting.GOLD))
                        .append(Text.literal(pvpBonus.getCount() + "x ").formatted(Formatting.WHITE))
                        .append(pvpBonus.getName().copy().formatted(Formatting.AQUA));
                world.getServer().getPlayerManager().broadcast(announcement, false);
            } else if (winnerPlayer != null) {
                winnerPlayer.sendMessage(
                        Text.literal("[Ruleta] Bono del bote. Premio extra: " + pvpBonus.getCount() + "x ")
                                .formatted(Formatting.GOLD)
                                .append(pvpBonus.getName().copy().formatted(totemBonus ? Formatting.AQUA : Formatting.WHITE)),
                        false
                );
            }
            if (totemBonus) {
                Vec3d bonusPos = Vec3d.ofCenter(this.pos);
                world.spawnParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        bonusPos.x, bonusPos.y + 0.7D, bonusPos.z,
                        28, 0.4D, 0.4D, 0.4D, 0.12D);
                world.playSound(null, this.pos, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.BLOCKS, 0.85F, 1.15F);
            }
        }

        String label = getCurrencyLabel(this.currencyIndex);
        this.lastResultText = winner.name() + " se llevó el bote completo de " + totalPot + " " + label;
        Text announce = Text.literal("[Ruleta] " + winner.name() + " ganó " + totalPot + " " + label + " en el bote de Todo o Nada")
                .formatted(Formatting.GOLD);
        Vec3d center = Vec3d.ofCenter(this.pos);
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(center) <= 45.0D * 45.0D) {
                p.sendMessage(announce, false);
            }
        }
        world.playSound(null, this.pos, ModSounds.RULETA_WIN, SoundCategory.BLOCKS, 1.2F, 1.05F);
        world.spawnParticles(ParticleTypes.FIREWORK, center.x, center.y + 0.7D, center.z, 26, 0.45D, 0.35D, 0.45D, 0.14D);

        this.pvpParticipants.clear();
    }

    private static ItemStack rollSoloStreakBonus(int streak, Random random) {
        if (streak == 2) {
            if (random.nextInt(100) >= 45) {
                return ItemStack.EMPTY;
            }
            int roll = random.nextInt(100);
            if (roll < 30) return new ItemStack(ModItem.TONY_COIN, 2);
            if (roll < 55) return new ItemStack(ModItem.CAFE_ANDATTI, 2);
            if (roll < 78) return new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 1);
            if (roll < 92) return new ItemStack(ModItem.GOLDEN_COCA_COLA_3L, 1);
            if (roll < 97) return new ItemStack(ModItem.NAZITOTEM, 1);
            return new ItemStack(ModItem.ISRATOTEM, 1);
        }
        if (streak == 3) {
            int roll = random.nextInt(100);
            if (roll < 25) return new ItemStack(ModItem.CAJA_MISTERIOSA_DRAFTEA, 1);
            if (roll < 48) return new ItemStack(ModItem.PIZZA_CROMICA, 1);
            if (roll < 68) return new ItemStack(ModItem.GOLDEN_CHOCOLATE_DEL_BIENESTAR, 2);
            if (roll < 82) return new ItemStack(ModItem.MANZANA_ESMERALDA, 1);
            if (roll < 89) return new ItemStack(ModItem.NAZITOTEM, 1);
            if (roll < 94) return new ItemStack(ModItem.ISRATOTEM, 1);
            if (roll < 98) return new ItemStack(ModItem.CUACKTOTEM, 1);
            return new ItemStack(ModItem.TECLATOTEM, 1);
        }
        int roll = random.nextInt(100);
        if (roll < 26) return new ItemStack(ModItem.CAJA_MISTERIOSA_DRAFTEA, 2);
        if (roll < 48) return new ItemStack(ModItem.PIZZA_CROMICA, 2);
        if (roll < 64) return new ItemStack(ModItem.MANZANA_ESMERALDA, 2);
        if (roll < 76) return new ItemStack(ModItem.ISRATOTEM, 1);
        if (roll < 86) return new ItemStack(ModItem.CUACKTOTEM, 1);
        if (roll < 93) return new ItemStack(ModItem.TECLATOTEM, 1);
        if (roll < 98) return new ItemStack(ModItem.SIXTOTEM, 1);
        return new ItemStack(ModItem.LONTOTEM, 1);
    }

    private static ItemStack rollPvpBonus(int participants, Random random) {
        int chance = participants >= 4 ? 50 : 25;
        if (random.nextInt(100) >= chance) {
            return ItemStack.EMPTY;
        }
        int roll = random.nextInt(100);
        if (roll < 30) return new ItemStack(ModItem.CAJA_MISTERIOSA_DRAFTEA, 1);
        if (roll < 55) return new ItemStack(ModItem.GOLDEN_HAMBURGUESA, 2);
        if (roll < 75) return new ItemStack(ModItem.PIZZA_CROMICA, 1);
        if (roll < 86) return new ItemStack(ModItem.NAZITOTEM, 1);
        if (roll < 93) return new ItemStack(ModItem.ISRATOTEM, 1);
        if (roll < 98) return new ItemStack(ModItem.CUACKTOTEM, 1);
        return new ItemStack(ModItem.SIXTOTEM, 1);
    }

    private static boolean isModTotem(Item item) {
        return item == ModItem.NAZITOTEM
                || item == ModItem.ISRATOTEM
                || item == ModItem.CUACKTOTEM
                || item == ModItem.TECLATOTEM
                || item == ModItem.SIXTOTEM
                || item == ModItem.LONTOTEM;
    }

    private static boolean isBigBonusItem(Item item) {
        return isModTotem(item)
                || item == ModItem.CAJA_MISTERIOSA_DRAFTEA
                || item == ModItem.PIZZA_CROMICA
                || item == ModItem.MANZANA_ESMERALDA;
    }

    private int getTotalPvpPot() {
        int sum = 0;
        for (PvpParticipant p : this.pvpParticipants) {
            sum += p.amount();
        }
        return sum;
    }

    private static boolean consumeCurrency(ServerPlayerEntity player, Item item, int amount) {
        if (player.isCreative()) {
            return true;
        }
        PlayerInventory inv = player.getInventory();
        if (inv.count(item) < amount) {
            return false;
        }
        int remaining = amount;
        for (int i = 0; i < inv.size() && remaining > 0; i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty() && stack.isOf(item)) {
                int take = Math.min(remaining, stack.getCount());
                stack.decrement(take);
                remaining -= take;
            }
        }
        inv.markDirty();
        return remaining == 0;
    }

    private void giveCurrency(ServerWorld world, @Nullable ServerPlayerEntity recipient, Item item, int amount) {
        int remaining = amount;
        int maxStack = Math.max(1, item.getMaxCount());
        while (remaining > 0) {
            int count = Math.min(remaining, maxStack);
            ItemStack stack = new ItemStack(item, count);
            if (recipient != null && recipient.isAlive() && recipient.getServerWorld() == world) {
                recipient.getInventory().offerOrDrop(stack);
            } else {
                ItemEntity drop = new ItemEntity(world, this.pos.getX() + 0.5D, this.pos.getY() + 1.15D, this.pos.getZ() + 0.5D, stack);
                world.spawnEntity(drop);
            }
            remaining -= count;
        }
    }

    private void syncBlockAndViewers(ServerWorld world) {
        this.markDirty();
        BlockState state = this.getCachedState();
        world.updateListeners(this.pos, state, state, Block.NOTIFY_LISTENERS);
        broadcastViewerState(world, false);
    }

    private void broadcastViewerState(ServerWorld world, boolean openScreen) {
        RuletaOpenPayload payload = buildOpenPayload(openScreen);
        Vec3d center = Vec3d.ofCenter(this.pos);
        for (ServerPlayerEntity p : world.getPlayers()) {
            if (p.squaredDistanceTo(center) <= 12.0D * 12.0D) {
                ServerPlayNetworking.send(p, payload);
            }
        }
    }

    @Override
    protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        nbt.putInt("Mode", this.mode);
        nbt.putInt("CurrencyIndex", this.currencyIndex);
        nbt.putInt("BetAmount", this.betAmount);
        nbt.putBoolean("SoloActive", this.soloActive);
        if (this.soloOwnerUuid != null) {
            nbt.putUuid("SoloOwnerUuid", this.soloOwnerUuid);
        }
        nbt.putString("SoloOwnerName", this.soloOwnerName);
        nbt.putInt("SoloPot", this.soloPot);
        nbt.putInt("SoloStreak", this.soloStreak);
        nbt.putBoolean("Spinning", this.spinning);
        nbt.putInt("SpinMode", this.spinMode);
        nbt.putInt("SpinTicksLeft", this.spinTicksLeft);
        nbt.putFloat("WheelAngle", this.wheelAngle);
        nbt.putFloat("SpinVelocity", this.spinVelocity);
        nbt.putString("LastResultText", this.lastResultText);

        NbtList list = new NbtList();
        for (PvpParticipant p : this.pvpParticipants) {
            NbtCompound tag = new NbtCompound();
            tag.putUuid("Uuid", p.uuid());
            tag.putString("Name", p.name());
            tag.putInt("Amount", p.amount());
            list.add(tag);
        }
        nbt.put("PvpParticipants", list);
    }

    @Override
    protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        this.mode = nbt.getInt("Mode");
        this.currencyIndex = Math.floorMod(nbt.getInt("CurrencyIndex"), 3);
        this.betAmount = nbt.contains("BetAmount") ? Math.max(1, nbt.getInt("BetAmount")) : getBetPresets(this.currencyIndex)[1];
        this.soloActive = nbt.getBoolean("SoloActive");
        this.soloOwnerUuid = nbt.containsUuid("SoloOwnerUuid") ? nbt.getUuid("SoloOwnerUuid") : null;
        this.soloOwnerName = nbt.getString("SoloOwnerName");
        this.soloPot = nbt.getInt("SoloPot");
        this.soloStreak = nbt.getInt("SoloStreak");
        this.spinning = nbt.getBoolean("Spinning");
        this.spinMode = nbt.getInt("SpinMode");
        this.spinTicksLeft = nbt.getInt("SpinTicksLeft");
        this.wheelAngle = nbt.getFloat("WheelAngle");
        this.prevWheelAngle = this.wheelAngle;
        this.spinVelocity = nbt.getFloat("SpinVelocity");
        this.lastResultText = nbt.contains("LastResultText") ? nbt.getString("LastResultText") : "Elige moneda y monto";

        this.pvpParticipants.clear();
        if (nbt.contains("PvpParticipants", NbtElement.LIST_TYPE)) {
            NbtList list = nbt.getList("PvpParticipants", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) {
                NbtCompound tag = list.getCompound(i);
                if (tag.containsUuid("Uuid")) {
                    this.pvpParticipants.add(new PvpParticipant(
                            tag.getUuid("Uuid"),
                            tag.getString("Name"),
                            tag.getInt("Amount")
                    ));
                }
            }
        }
        if (!this.soloActive && this.pvpParticipants.isEmpty()) {
            int[] presets = getBetPresets(this.currencyIndex);
            boolean validPreset = false;
            for (int p : presets) {
                if (p == this.betAmount) {
                    validPreset = true;
                    break;
                }
            }
            if (!validPreset) {
                this.betAmount = presets[1];
            }
        }
    }

    @Override
    public @Nullable Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
