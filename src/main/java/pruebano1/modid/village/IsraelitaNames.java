package pruebano1.modid.village;

import java.util.UUID;

/**
 * Pool de nombres comunes israelíes emparejados por género según la variante de skin del Israelita.
 */
public final class IsraelitaNames {

    public static final int SKIN_COUNT = 8;

    private static final String[] MALE_NAMES = new String[] {
            "Noam", "David", "Uri", "Ariel", "Yossi", "Moshe", "Eitan", "Daniel",
            "Yonatan", "Itai", "Omer", "Avi", "Eli", "Lior", "Amir", "Nadav",
            "Shimon", "Yaakov", "Levi", "Yehuda", "Shlomo", "Gideon", "Boaz", "Ilan",
            "Rami", "Zvi", "Tal", "Gilad", "Chaim", "Ido", "Alon", "Roee",
            "Yuval", "Matan", "Asaf", "Barak", "Doron", "Ehud", "Nir", "Oz",
            "Yair", "Avraham", "Yitzhak", "Menachem", "Tamir", "Tomer", "Yaniv", "Erez"
    };

    private static final String[] FEMALE_NAMES = new String[] {
            "Noa", "Tamar", "Maya", "Shira", "Yael", "Talia", "Avigail", "Ayala",
            "Miriam", "Rivka", "Leah", "Esther", "Michal", "Liora", "Dalia", "Hadas",
            "Roni", "Noga", "Adi", "Gal", "Chen", "Eden", "Shani", "Mor",
            "Inbar", "Orli", "Rut", "Naomi", "Sarit", "Yarden", "Galia", "Ayelet"
    };

    private IsraelitaNames() {
    }

    public static int getSkinVariant(UUID uuid) {
        return Math.floorMod(uuid.getLeastSignificantBits(), SKIN_COUNT);
    }

    public static boolean isFemaleSkinVariant(int variant) {
        return variant == 4 || variant == 6 || variant == 7;
    }

    public static String pickForUuid(UUID uuid) {
        long h = uuid.getMostSignificantBits() ^ Long.rotateRight(uuid.getLeastSignificantBits(), 17);
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        h *= 0xc4ceb9fe1a85ec53L;
        h ^= h >>> 33;

        String[] pool = isFemaleSkinVariant(getSkinVariant(uuid)) ? FEMALE_NAMES : MALE_NAMES;
        return pool[Math.floorMod(h, pool.length)];
    }
}
