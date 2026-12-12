CREATE TABLE IF NOT EXISTS forgems_damage_skins (
 character_id INT NOT NULL, skin_id INT NOT NULL,
 acquired_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(character_id,skin_id),
 CONSTRAINT fk_forge_damage_skin_owner FOREIGN KEY(character_id) REFERENCES characters(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS forgems_damage_skin_state (
 character_id INT NOT NULL PRIMARY KEY, active_skin INT NOT NULL DEFAULT 0,
 CONSTRAINT fk_forge_damage_skin_state_owner FOREIGN KEY(character_id) REFERENCES characters(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;