package server;

import client.Character;
import client.Client;
import net.packet.*;
import tools.DatabaseConnection;
import java.sql.*;
import java.util.*;

/** Durable, character-owned event rewards. All selections are checked by the server. */
public final class ForgeDamageSkinService {
 private ForgeDamageSkinService() {}
 private static final Set<Integer> CATALOG=loadCatalog();
 private static final Map<Client,Boolean> READY=Collections.synchronizedMap(new WeakHashMap<>());
 private static Set<Integer> loadCatalog(){try(var in=ForgeDamageSkinService.class.getResourceAsStream("/forgems-damage-skins.txt")){if(in==null)throw new IllegalStateException("Missing skin catalog");var ids=new TreeSet<Integer>();for(String s:new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).split("\\s+"))if(!s.isBlank())ids.add(Integer.parseInt(s));return Collections.unmodifiableSet(ids);}catch(Exception e){throw new ExceptionInInitializerError(e);}}
 public static Set<Integer> catalog(){return CATALOG;}
 private static OutPacket packet(int opcode){OutPacket p=new ByteBufOutPacket();p.writeShort(opcode);return p;}
 public static int active(int characterId)throws SQLException{try(var c=DatabaseConnection.getConnection();var q=c.prepareStatement("SELECT active_skin FROM forgems_damage_skin_state WHERE character_id=?")){q.setInt(1,characterId);try(var r=q.executeQuery()){return r.next()?r.getInt(1):0;}}}
 public static SortedSet<Integer> owned(int characterId)throws SQLException{var ids=new TreeSet<Integer>();try(var c=DatabaseConnection.getConnection();var q=c.prepareStatement("SELECT skin_id FROM forgems_damage_skins WHERE character_id=? ORDER BY skin_id")){q.setInt(1,characterId);try(var r=q.executeQuery()){while(r.next())ids.add(r.getInt(1));}}return ids;}
 public static boolean grant(int characterId,int skinId)throws SQLException{if(!CATALOG.contains(skinId))throw new IllegalArgumentException("Unknown skin ID "+skinId);try(var c=DatabaseConnection.getConnection();var q=c.prepareStatement("INSERT IGNORE INTO forgems_damage_skins(character_id,skin_id) VALUES(?,?)")){q.setInt(1,characterId);q.setInt(2,skinId);return q.executeUpdate()==1;}}
 public static boolean apply(Character player,int skinId)throws SQLException{synchronized(player){if(skinId!=0&&!owned(player.getId()).contains(skinId))return false;if(skinId!=0&&!CATALOG.contains(skinId))return false;try(var c=DatabaseConnection.getConnection();var q=c.prepareStatement("INSERT INTO forgems_damage_skin_state(character_id,active_skin) VALUES(?,?) ON DUPLICATE KEY UPDATE active_skin=VALUES(active_skin)")){q.setInt(1,player.getId());q.setInt(2,skinId);q.executeUpdate();}sync(player.getClient());broadcast(player,skinId);return true;}}
 private static Packet identity(int cid,int skin){var p=packet(0x173);p.writeInt(cid);p.writeInt(skin);return p;}
 public static void broadcast(Character player,int skin){if(player.getMap()!=null)for(var target:player.getMap().getCharacters())if(READY.containsKey(target.getClient()))target.getClient().sendPacket(identity(player.getId(),skin));}
 public static void sync(Client client)throws SQLException{var player=client.getPlayer();if(player==null||!READY.containsKey(client))return;var ids=owned(player.getId());var p=packet(0x170);p.writeShort(CATALOG.size());for(int id:CATALOG){p.writeInt(id);p.writeLong(-1);}client.sendPacket(p);p=packet(0x171);int selected=active(player.getId());p.writeInt(selected);p.writeShort(ids.size());for(int id:ids)p.writeInt(id);client.sendPacket(p);client.sendPacket(identity(player.getId(),selected));if(player.getMap()!=null){for(var other:player.getMap().getCharacters())if(other.getId()!=player.getId())client.sendPacket(identity(other.getId(),active(other.getId())));broadcast(player,selected);}}
 public static void handle(Client client,int action,int skin)throws SQLException{if(client.getPlayer()==null)return;if(action==0){READY.put(client,true);ForgeStarterService.syncBulb(client.getPlayer());sync(client);return;}if(!READY.containsKey(client))return;boolean ok=action==1&&apply(client.getPlayer(),skin);var p=packet(0x172);p.writeByte(action);p.writeByte(ok?1:0);p.writeInt(skin);p.writeInt(client.getPlayer().getMeso());client.sendPacket(p);}
}
