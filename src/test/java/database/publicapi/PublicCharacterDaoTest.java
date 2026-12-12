package database.publicapi;

import org.jdbi.v3.core.Handle;
import org.jdbi.v3.core.Jdbi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PublicCharacterDaoTest {
    private Jdbi jdbi;
    private PublicCharacterDao dao;

    @BeforeEach
    void setUp() {
        String name = "public_character_" + UUID.randomUUID().toString().replace('-', '_');
        jdbi = Jdbi.create("jdbc:h2:mem:%s;MODE=MySQL;DB_CLOSE_DELAY=-1".formatted(name));
        try (Handle handle = jdbi.open()) {
            handle.execute("""
                    CREATE TABLE characters (
                        id INT PRIMARY KEY,
                        `name` VARCHAR(13),
                        gm TINYINT NOT NULL,
                        level INT NOT NULL,
                        job INT NOT NULL,
                        reborns BIGINT NOT NULL,
                        gender INT NOT NULL,
                        skincolor INT NOT NULL,
                        face INT NOT NULL,
                        hair INT NOT NULL
                    )
                    """);
            handle.execute("""
                    CREATE TABLE inventoryitems (
                        inventoryitemid INT PRIMARY KEY,
                        characterid INT,
                        itemid INT,
                        inventorytype INT,
                        position INT
                    )
                    """);
        }
        dao = new PublicCharacterDao(jdbi::open);
    }

    @Test
    void loadsPlayerSafeProfileAndEquippedAppearanceCaseInsensitively() {
        insertCharacter(1, "Casey", 0);
        try (Handle handle = jdbi.open()) {
            handle.execute("INSERT INTO inventoryitems VALUES (1, 1, 1002140, -1, -1)");
            handle.execute("INSERT INTO inventoryitems VALUES (2, 1, 1302000, -1, -11)");
            handle.execute("INSERT INTO inventoryitems VALUES (3, 1, 2000000, 2, 1)");
        }

        PublicCharacterDao.CharacterData character = dao.findPublicByName("casey").orElseThrow();

        assertEquals("Casey", character.characterName());
        assertEquals(200, character.level());
        assertEquals(112, character.jobId());
        assertEquals(247L, character.rebirths());
        assertEquals(30000, character.hair());
        assertEquals(java.util.List.of(1302000, 1002140), character.equippedItemIds());
    }

    @Test
    void excludesStaffCharacters() {
        insertCharacter(2, "HiddenGM", 2);

        Optional<PublicCharacterDao.CharacterData> result = dao.findPublicByName("HiddenGM");

        assertTrue(result.isEmpty());
    }

    @Test
    void browsesAlphabeticalAndOtherGroupsWithoutExposingStaff() {
        insertCharacter(3, "Casey", 0);
        insertCharacter(4, "cinder", 0);
        insertCharacter(5, "2Forged", 0);
        insertCharacter(6, "_Smith", 0);
        insertCharacter(7, "CipherGM", 2);

        assertEquals(java.util.List.of("Casey", "cinder"),
                dao.browsePublicByInitial("C", 100).stream()
                        .map(PublicCharacterDao.CharacterSummaryData::characterName)
                        .toList());
        assertEquals(java.util.List.of("2Forged", "_Smith"),
                dao.browsePublicByInitial("OTHER", 100).stream()
                        .map(PublicCharacterDao.CharacterSummaryData::characterName)
                        .toList());
    }

    private void insertCharacter(int id, String characterName, int gm) {
        try (Handle handle = jdbi.open()) {
            handle.createUpdate("""
                            INSERT INTO characters
                                (id, `name`, gm, level, job, reborns, gender, skincolor, face, hair)
                            VALUES
                                (:id, :name, :gm, 200, 112, 247, 0, 3, 20000, 30000)
                            """)
                    .bind("id", id)
                    .bind("name", characterName)
                    .bind("gm", gm)
                    .execute();
        }
    }
}
