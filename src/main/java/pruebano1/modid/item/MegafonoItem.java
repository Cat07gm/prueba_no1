package pruebano1.modid.item;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import pruebano1.modid.ModSounds;

import java.util.List;

/**
 * Megáfono portátil del casino con máximo 3 usos: lanza un bocinazo en el área
 * acompañado de un anuncio comunitario para Los MoMos.
 */
public class MegafonoItem extends Item {

    private static final String[] ANNOUNCEMENTS = {
            "Aviso parroquial para Los MoMos: el último en entrar a la dungeon invita las fichas",
            "Atención en la sala: recuerden revisar el Mural de Muertes antes de hacerse los valientes",
            "Comunicado urgente del Casino: el que pierda en la Ruleta paga el Yakult de todos",
            "Mensaje de servicio: si alguien cae en combate no se rían primero y luego lo levantan",
            "Boletín de Los MoMos: favor de no molestar al Pibble mientras está chambeando",
            "Alerta de seguridad: se busca al dueño de un Token Fornait sospechoso tirado en el piso"
    };

    public MegafonoItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (world instanceof ServerWorld serverWorld && user instanceof ServerPlayerEntity player) {
            player.getItemCooldownManager().set(stack, 100); // 5s entre usos

            Vec3d look = player.getRotationVector().normalize();
            Vec3d origin = player.getEyePos().add(look.multiply(0.9D));
            serverWorld.playSound(
                    null, player.getX(), player.getY(), player.getZ(),
                    ModSounds.MEGAFONO_USE, SoundCategory.PLAYERS, 1.35F, 1.0F
            );

            for (int i = 0; i < 6; i++) {
                Vec3d p = origin.add(look.multiply(0.65D * i));
                serverWorld.spawnParticles(ParticleTypes.NOTE, p.x, p.y, p.z, 2, 0.25D, 0.25D, 0.25D, 0.5D);
                if (i % 2 == 0) {
                    serverWorld.spawnParticles(ParticleTypes.POOF, p.x, p.y, p.z, 2, 0.15D, 0.15D, 0.15D, 0.03D);
                }
            }

            // Empuje ligero y bromista a entidades justo delante sin causar daño
            Box coneBox = new Box(player.getBlockPos()).expand(5.5D);
            List<Entity> nearby = serverWorld.getOtherEntities(player, coneBox, e -> e.isAlive() && !e.isSpectator() && !e.hasVehicle());
            for (Entity e : nearby) {
                Vec3d delta = e.getPos().subtract(player.getPos());
                double horizLen = Math.hypot(delta.x, delta.z);
                if (horizLen > 0.05D && horizLen <= 5.0D) {
                    Vec3d horizDir = new Vec3d(delta.x / horizLen, 0.0D, delta.z / horizLen);
                    double forwardDot = horizDir.x * look.x + horizDir.z * look.z;
                    if (forwardDot > 0.4D) {
                        e.addVelocity(horizDir.x * 0.42D, 0.14D, horizDir.z * 0.42D);
                        e.velocityModified = true;
                    }
                }
            }

            String line = ANNOUNCEMENTS[serverWorld.getRandom().nextInt(ANNOUNCEMENTS.length)];
            Text broadcast = Text.literal("[Megáfono · " + player.getName().getString() + "] ")
                    .formatted(Formatting.GOLD)
                    .append(Text.literal(line).formatted(Formatting.WHITE));

            double radiusSq = 40.0D * 40.0D;
            for (ServerPlayerEntity p : serverWorld.getPlayers()) {
                if (p.squaredDistanceTo(player) <= radiusSq) {
                    p.sendMessage(broadcast, false);
                }
            }

            if (!player.isCreative()) {
                stack.damage(1, player, LivingEntity.getSlotForHand(hand));
            }
        }
        return ActionResult.SUCCESS;
    }
}
