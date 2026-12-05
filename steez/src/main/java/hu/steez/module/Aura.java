package hu.steez.module;

import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

/** Részecske-aura a karaktered körül (csak te látod). Típus, alakzat, mennyiség, sugár, magasság, sebesség állítható. */
public final class Aura extends SteezModule {
    public static final String[] PARTICLES = {
            "Cherry Petals", "End Rod", "Flame", "Soul Fire", "Snowflake", "Glow", "Electric Spark", "Enchant",
            "Happy Villager", "Heart", "Note", "Crit", "Portal", "Witch", "Cloud", "Sculk Soul", "Totem"};
    public static final String[] SHAPES = {"Ring", "Spiral", "Halo", "Wings", "Orbit", "Cloud"};

    private static ParticleEffect type(int i) {
        return switch (i) {
            case 0 -> ParticleTypes.CHERRY_LEAVES;
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.FLAME;
            case 3 -> ParticleTypes.SOUL_FIRE_FLAME;
            case 4 -> ParticleTypes.SNOWFLAKE;
            case 5 -> ParticleTypes.GLOW;
            case 6 -> ParticleTypes.ELECTRIC_SPARK;
            case 7 -> ParticleTypes.ENCHANT;
            case 8 -> ParticleTypes.HAPPY_VILLAGER;
            case 9 -> ParticleTypes.HEART;
            case 10 -> ParticleTypes.NOTE;
            case 11 -> ParticleTypes.CRIT;
            case 12 -> ParticleTypes.PORTAL;
            case 13 -> ParticleTypes.WITCH;
            case 14 -> ParticleTypes.CLOUD;
            case 15 -> ParticleTypes.SCULK_SOUL;
            default -> ParticleTypes.TOTEM_OF_UNDYING;
        };
    }

    private int tick;

    public Aura() {
        super("Particle Aura",
                "Particles around your character. Particle: 0 Cherry, 1 End Rod, 2 Flame, 3 Soul Fire, 4 Snowflake, 5 Glow, 6 Spark, 7 Enchant, 8 Villager, 9 Heart, 10 Note, 11 Crit, 12 Portal, 13 Witch, 14 Cloud, 15 Sculk Soul, 16 Totem. "
                        + "Shape: 0 Ring, 1 Spiral, 2 Halo, 3 Wings, 4 Orbit, 5 Cloud.",
                Category.VISUAL);
        num("Particle", 0, 0, PARTICLES.length - 1, 1);
        num("Shape", 3, 0, SHAPES.length - 1, 1);
        num("Amount", 6, 1, 30, 1);
        num("Radius", 0.9, 0.3, 2.5, 0.1);
        num("Height", 1.0, 0.0, 2.2, 0.1);
        num("Speed", 4, 1, 12, 1);
        bool("Hide in first person", false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || mc.isPaused()) return;
        if (getBool("Hide in first person") && mc.options.getPerspective().isFirstPerson()) return;
        tick++;
        ParticleEffect p = type((int) getNum("Particle"));
        int shape = (int) getNum("Shape"), n = (int) getNum("Amount");
        double r = getNum("Radius"), hgt = getNum("Height"), sp = getNum("Speed") * 0.03;
        double t = tick * sp;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double yaw = Math.toRadians(mc.player.getYaw());
        double bx = Math.sin(yaw), bz = -Math.cos(yaw);   // hátra
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);  // jobbra
        for (int i = 0; i < n; i++) {
            double f = i / (double) n, x, y, z;
            switch (shape) {
                case 0 -> { double a = t + f * Math.PI * 2; x = px + Math.cos(a) * r; z = pz + Math.sin(a) * r; y = py + hgt; }
                case 1 -> { double a = t * 2 + f * Math.PI * 4; x = px + Math.cos(a) * r; z = pz + Math.sin(a) * r; y = py + f * 2.0; }
                case 2 -> { double a = t + f * Math.PI * 2; x = px + Math.cos(a) * 0.35; z = pz + Math.sin(a) * 0.35; y = py + 2.2 + hgt * 0.2; }
                case 3 -> {
                    double side = (i % 2 == 0) ? 1 : -1;
                    double s = (i / 2) / (double) Math.max(1, n / 2);
                    double flap = Math.sin(t * 3) * 0.25;
                    double lat = side * (0.25 + s * r * (1 + flap));
                    double up = 0.9 + hgt * 0.5 + Math.sin(s * Math.PI) * 0.6 - s * 0.3;
                    x = px + rx * lat + bx * (0.35 + s * 0.2); z = pz + rz * lat + bz * (0.35 + s * 0.2); y = py + up;
                }
                case 4 -> { double a = t * (1 + (i % 3)) + f * Math.PI * 2; x = px + Math.cos(a) * r; z = pz + Math.sin(a) * r; y = py + 0.4 + (i % 3) * 0.6 + Math.sin(t + i) * 0.2; }
                default -> { x = px + (Math.random() - 0.5) * r * 2; z = pz + (Math.random() - 0.5) * r * 2; y = py + Math.random() * 2.0; }
            }
            mc.particleManager.addParticle(p, x, y, z, 0, 0.01, 0);
        }
    }
}
