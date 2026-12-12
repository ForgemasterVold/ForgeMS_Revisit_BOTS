package server.maps.fmboss;

import constants.id.MobId;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Lowest-to-highest threat order used directly by Hrothgar's menu. */
public enum ForgeFmBossDefinition {
    MANO("Mano", MobId.MANO),
    STUMPY("Stumpy", MobId.STUMPY),
    FAUST("Faust", MobId.FAUST),
    MUSHMOM("Mushmom", MobId.MUSHMOM),
    DYLE("Dyle", MobId.DYLE),
    ZOMBIE_MUSHMOM("Zombie Mushmom", MobId.ZOMBIE_MUSHMOM),
    TAE_ROON("Tae Roon", MobId.TAE_ROON),
    KING_SAGE_CAT("King Sage Cat", MobId.KING_SAGE_CAT),
    ELIZA("Eliza", MobId.ELIZA),
    SNOWMAN("Snowman", MobId.SNOWMAN),
    CRIMSON_BALROG("Crimson Balrog", MobId.CRIMSON_BALROG),
    BLUE_MUSHMOM("Blue Mushmom", MobId.BLUE_MUSHMOM),
    HEADLESS_HORSEMAN("Headless Horseman", MobId.HEADLESS_HORSEMAN),
    PIANUS("Pianus", MobId.PIANUS_R),
    BIGFOOT("Bigfoot", MobId.BIGFOOT),
    BLACK_CROW("Black Crow", MobId.BLACK_CROW),
    ANEGO("Anego", MobId.ANEGO),
    BOSS_9300303("Sky Mushroom of the Maze I", 9300303),
    BOSS_9300304("Sky Mushroom of the Maze II", 9300304),
    BOSS_9300305("Sky Mushroom of the Maze III", 9300305),
    BOSS_9300306("Sky Mushroom of the Maze IV", 9300306),
    BOSS_9300307("Sky Mushroom of the Maze V", 9300307),
    BOSS_9300309("Rash of the Maze", 9300309),
    BOSS_9300310("Sand Rabbit of the Maze", 9300310),
    BOSS_9300312("Pigmy that lays Golden Eggs", 9300312),
    BOSS_9300331("Gaga", 9300331),
    BOSS_9300308("Sky Mushroom of the Maze VI", 9300308),
    BOSS_9300367("Witch Bear", 9300367),
    BOSS_9500317("Kid Snowman", 9500317),
    BOSS_9501015("Boss", 9501015),
    BOSS_9300339("Space Mateon", 9300339),
    BOSS_9420015("NooNoo", 9420015),
    BOSS_9500194("Mirror Ghost", 9500194),
    BOSS_9500303("Mirror Ghost 2", 9500303),
    BOSS_9500304("Mirror Ghost 3", 9500304),
    BOSS_9500373("Machine MT-09", 9500373),
    BOSS_9300269("So Gong", 9300269),
    BOSS_9400319("Cross (Easy)", 9400319),
    BOSS_9400708("Snowman1", 9400708),
    BOSS_9400609("Andras", 9400609),
    BOSS_9400610("Amdusias", 9400610),
    BOSS_9400611("Crocell", 9400611),
    BOSS_9400612("Marbas", 9400612),
    BOSS_9400613("Valefor", 9400613),
    BOSS_9300285("Puppeteer", 9300285),
    BOSS_9400641("Olivia", 9400641),
    BOSS_9400633("Astaroth", 9400633),
    BOSS_3300005("Grey Yeti and King Pepe", 3300005),
    BOSS_3300006("Gold Yeti and King Pepe", 3300006),
    BOSS_3300007("White Yeti and King Pepe", 3300007),
    BOSS_9400635("Cursed Frog", 9400635),
    BOSS_9400637("Cursed Black Cat", 9400637),
    BOSS_9500182("Watermelon Guard Hogol", 9500182),
    BOSS_3220001("Deo", 3220001),
    BOSS_3300008("Prime Minister", 3300008),
    BOSS_9500318("Angry Snowman", 9500318),
    BOSS_9500179("Transformed Snack Bar", 9500179),
    BOSS_9300003("King Slime", 9300003),
    BOSS_9300160("Blue Flower Serpent", 9300160),
    BOSS_9300161("Red Flower Serpent", 9300161),
    BOSS_9400320("Cross (Medium)", 9400320),
    BOSS_4220000("Seruf", 4220000),
    BOSS_9300348("Giant", 9300348),
    BOSS_4130103("Rombot", 4130103),
    BOSS_9300010("Rombad from Another Dimension", 9300010),
    BOSS_6400007("Baby Balrog", 6400007),
    BOSS_4300013("Spirit of Rock", 4300013),
    BOSS_9300326("Unknown Jr. Balrog", 9300326),
    BOSS_5220004("Giant Centipede", 5220004),
    BOSS_9300327("Balrog Corpse", 9300327),
    BOSS_9400709("Snowman2", 9400709),
    BOSS_9300315("Buffy", 9300315),
    BOSS_9300316("Soul Teddy", 9300316),
    BOSS_5120100("MT-09", 5120100),
    BOSS_9300350("Mu Gong's Shadow", 9300350),
    BOSS_9300351("Shadow Knight", 9300351),
    BOSS_9300317("Lazy Buffy", 9300317),
    BOSS_5220000("King Clang", 5220000),
    BOSS_6400008("Jr. Balrog", 6400008),
    BOSS_5090000("Shade", 5090000),
    BOSS_9300012("Alishar", 9300012),
    BOSS_9300318("Master Soul Teddy", 9300318),
    BOSS_9300319("Klock", 9300319),
    BOSS_5220003("Timer", 5220003),
    BOSS_9400572("Geist Balrog", 9400572),
    BOSS_9400710("Snowman3", 9400710),
    BOSS_9300119("Lord Pirate", 9300119),
    BOSS_9400569("Big Puff Daddy", 9400569),
    BOSS_9300320("Buffoon", 9300320),
    BOSS_6090003("Scholar Ghost", 6090003),
    BOSS_9300321("Deep Buffoon", 9300321),
    BOSS_9300355("Shapeshifter", 9300355),
    BOSS_9300105("Angry Lord Pirate", 9300105),
    BOSS_6090004("Rurumo", 6090004),
    BOSS_6090001("Snow Witch", 6090001),
    BOSS_9300322("Ghost Pirate", 9300322),
    BOSS_6220001("Zeno", 6220001),
    BOSS_9300180("Poison Golem", 9300180),
    BOSS_9300039("Papa Pixie", 9300039),
    BOSS_6300004("Pachu", 6300004),
    BOSS_9300323("Death Teddy", 9300323),
    BOSS_6090002("Bamboo Warrior", 6090002),
    BOSS_9300106("Enraged Lord Pirate", 9300106),
    BOSS_9300324("Viking", 9300324),
    BOSS_9500319("Giant Snowman", 9500319),
    BOSS_9400606("Giant Cake", 9400606),
    BOSS_7130400("Yellow King Goblin", 7130400),
    BOSS_7130401("Blue King Goblin", 7130401),
    BOSS_7130402("Green King Goblin", 7130402),
    BOSS_6400004("Opachu", 6400004),
    BOSS_7220001("Nine-Tailed Fox", 7220001),
    BOSS_9400321("Cross (Hard)", 9400321),
    BOSS_7120100("Gatekeeper Nex", 7120100),
    BOSS_9300107("Peeking Lord Pirate", 9300107),
    BOSS_9500323("Kitty from Cheese Storage", 9500323),
    BOSS_9500336("P Junior", 9500336),
    BOSS_9300266("High Darkstar", 9300266),
    BOSS_6090000("Riche", 6090000),
    BOSS_8510100("Bloody Boom", 8510100),
    BOSS_9300181("Charged Poison Golem", 9300181),
    BOSS_7090000("Security Camera", 7090000),
    BOSS_7130602("Thorny Vine", 7130602),
    BOSS_7220003("Bergamot", 7220003),
    BOSS_9300267("Low Darkstar", 9300267),
    BOSS_9300085("Jr. Balrog in Another World", 9300085),
    BOSS_9300092("Jr. Balrog in Forgotten Shrine", 9300092),
    BOSS_9001008("Shadow Kyrin's Clone", 9001008),
    BOSS_9001001("Grendel the Really Old's Clone", 9001001),
    BOSS_9400536("Geist Balrog Phase 1", 9400536),
    BOSS_9001002("Athena Pierce's Clone", 9001002),
    BOSS_9001003("Dark Lord's Clone", 9001003),
    BOSS_9300088("Dark Lord's Disciple", 9300088),
    BOSS_9001004("Shadow Kyrin", 9001004),
    BOSS_9001000("Dances with Balrog's Clone", 9001000),
    BOSS_9001009("Master of Disguise", 9001009),
    BOSS_9001013("Thief Crow", 9001013),
    BOSS_8090000("Deet and Roi", 8090000),
    BOSS_9420542("Targa", 9420542),
    BOSS_9420547("Scarlion Boss", 9420547),
    BOSS_8220010("Dunas", 8220010),
    BOSS_9300139("Frankenroid", 9300139),
    BOSS_9300140("Angry Frankenroid", 9300140),
    BOSS_8220002("Chimera", 8220002),
    BOSS_8220009("Snack Bar", 8220009),
    BOSS_9300182("Super-Charged Poison Golem", 9300182),
    BOSS_8220011("Aufheben", 8220011),
    BOSS_9500316("Snow Yeti", 9500316),
    BOSS_9300287("Snowman of Competence", 9300287),
    BOSS_9300288("Crimson Balrog of Competence", 9300288),
    BOSS_9300289("Snipe of Competence", 9300289),
    BOSS_9300290("Lilynouch of Competence", 9300290),
    BOSS_8220012("Oberon", 8220012),
    BOSS_9400120("Male Boss", 9400120),
    BOSS_8220013("Nibelung", 8220013),
    BOSS_9400514("Geist Balrog Phase 3", 9400514),
    BOSS_9300295("The Dangerous Tree of the Maze", 9300295),
    BOSS_9300296("The Cool Shade of the Maze", 9300296),
    BOSS_9300094("Crimson Balrog the Kidnapper", 9300094),
    BOSS_9400537("Geist Balrog Phase 2", 9400537),
    BOSS_9300291("Advanced Manon", 9300291),
    BOSS_9300292("Advanced Griffey", 9300292),
    BOSS_9300293("Advanced Leviathan", 9300293),
    BOSS_9300294("Advanced Pianus", 9300294),
    BOSS_9420513("Capt. Latanica", 9420513),
    BOSS_9400594("Master Guardian", 9400594),
    BOSS_9420543("Angry Targa", 9420543),
    BOSS_9420548("Angry Scarlion Boss", 9420548),
    BOSS_8180000("Manon", 8180000),
    BOSS_8180001("Griffey", 8180001),
    BOSS_8830000("Balrog", 8830000),
    BOSS_9300086("The Elemental Thanatos", 9300086),
    BOSS_9300028("Ergoth", 9300028),
    BOSS_9300089("Phoenix", 9300089),
    BOSS_9300090("Freezer", 9300090),
    BOSS_9400596("Scarlet Phoenix", 9400596),
    BOSS_9400597("Azure Ocelot", 9400597),
    BOSS_8220003("Leviathan", 8220003),
    BOSS_9300158("Kyrin", 9300158),
    BOSS_9300159("Inferno Kyrin", 9300159),
    BOSS_8220004("Dodo", 8220004),
    BOSS_5090001("Master Dummy", 5090001),
    BOSS_9400590("Margana", 9400590),
    BOSS_9400592("Rellik", 9400592),
    BOSS_9400593("Hsalf", 9400593),
    BOSS_9400591("Red Nirg", 9400591),
    BOSS_8220005("Lilynouch", 8220005),
    BOSS_9001014("Uncontrollable Maha", 9001014),
    BOSS_9001010("Black Witch", 9001010),
    BOSS_9420544("Furious Targa", 9420544),
    BOSS_9420549("Furious Scarlion Boss", 9420549),
    BOSS_8220006("Lyka", 8220006),
    BOSS_9300215("Mu Gong Merits", 9300215),
    BOSS_9400112("Bodyguard A", 9400112),
    BOSS_9400113("Bodyguard B", 9400113),
    BOSS_9400300("The Boss", 9400300),
    BOSS_9400589("MV", 9400589),
    BOSS_9300314("Witch Cat", 9300314),
    BOSS_9300325("Cat Sleeping Spot", 9300325),
    BOSS_9300311("Bam Bam Cat", 9300311);

    private final String displayName;
    private final int mobId;
    private final boolean menuEnabled;

    ForgeFmBossDefinition(String displayName, int mobId) {
        this(displayName, mobId, true);
    }

    ForgeFmBossDefinition(String displayName, int mobId, boolean menuEnabled) {
        this.displayName = displayName;
        this.mobId = mobId;
        this.menuEnabled = menuEnabled;
    }

    public String displayName() {
        return displayName;
    }

    public int mobId() {
        return mobId;
    }

    public boolean menuEnabled() {
        return menuEnabled;
    }

    public int menuPosition() {
        return ordinal() + 1;
    }

    public static List<ForgeFmBossDefinition> menuOrder() {
        return Arrays.stream(values()).filter(ForgeFmBossDefinition::menuEnabled)
                .sorted(java.util.Comparator.comparingLong((ForgeFmBossDefinition b) -> server.life.LifeFactory.getMonster(b.mobId()).getMaxHpLong()).thenComparingInt(b -> Math.max(server.life.LifeFactory.getMonster(b.mobId()).getStats().getPADamage(),server.life.LifeFactory.getMonster(b.mobId()).getStats().getMADamage())).thenComparingInt(b -> server.life.LifeFactory.getMonster(b.mobId()).getLevel()).thenComparing(ForgeFmBossDefinition::displayName)).toList();
    }

    public static List<ForgeFmBossDefinition> allDefinitions() {
        return List.of(values());
    }

    public static Optional<ForgeFmBossDefinition> fromSelection(int selection) {
        return Arrays.stream(values()).filter(boss -> boss.ordinal() == selection).findFirst();
    }

    public static boolean containsMobId(int mobId) {
        return Arrays.stream(values()).anyMatch(boss -> boss.mobId == mobId);
    }
}
