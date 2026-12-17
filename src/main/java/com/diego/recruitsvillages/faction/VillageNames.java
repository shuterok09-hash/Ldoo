/*
 * Decompiled with CFR 0.152.
 */
package com.diego.recruitsvillages.faction;

import java.util.Random;

public final class VillageNames {
    private static final String[] PREFIX = new String[]{"Oak", "Stone", "Green", "Black", "White", "Red", "Gold", "Silver", "Iron", "Ash", "Fair", "Cold", "Bright", "Long", "High", "Deep", "West", "East", "North", "South", "Wind", "River", "Thorn", "Wolf", "Raven", "Elm", "Frost", "Amber", "Dun", "Mor", "Bram", "Hazel", "Crow", "Fen", "Grim", "Hollow", "Marsh", "Pine", "Rook", "Sable", "Storm", "Bay", "Briar", "Cliff", "Dust", "Ember", "Glen", "Hart", "Mist", "Salt"};
    private static final String[] SUFFIX = new String[]{"field", "ford", "haven", "hollow", "burg", "ton", "wick", "dale", "stead", "crest", "mere", "reach", "gate", "watch", "hold", "moor", "vale", "shire", "wood", "bury", "brook", "cliff", "combe", "fell", "garth", "heath", "march", "ridge", "thorpe", "wold"};
    private static final String[] STANDALONE = new String[]{"Ravenmoor", "Blackmere", "Ashenford", "Greywatch", "Thornvale", "Oldkeep", "Highmarch", "Duskhollow", "Ironcross", "Stormgarth", "Wolfden", "Fenwick", "Brambury", "Coldreach", "Emberfell", "Saltcliff", "Mistwood", "Rookhaven", "Hartsdale", "Glenmoor"};
    private static final String[] DESCRIPTOR = new String[]{"Watch", "Cross", "Keep", "Rest", "Ford", "Gate", "March", "Hold", "Reach", "End", "Bastion", "Rise", "Row", "Bend", "Fields"};
    private static final String[] ROMAN = new String[]{"II", "III", "Cross", "Keep", "End"};

    public static String forRegion(int regionX, int regionZ) {
        long h = (long)regionX * -7046029254386353131L ^ (long)regionZ * -4417276706812531889L;
        Random r = new Random(h);
        return switch (r.nextInt(5)) {
            case 0, 1, 2 -> VillageNames.compound(r);
            case 3 -> STANDALONE[r.nextInt(STANDALONE.length)];
            default -> PREFIX[r.nextInt(PREFIX.length)] + " " + DESCRIPTOR[r.nextInt(DESCRIPTOR.length)];
        };
    }

    private static String compound(Random r) {
        String name = PREFIX[r.nextInt(PREFIX.length)] + SUFFIX[r.nextInt(SUFFIX.length)];
        if (r.nextInt(5) == 0) {
            name = name + " " + ROMAN[r.nextInt(ROMAN.length)];
        }
        return name;
    }

    private VillageNames() {
    }
}

