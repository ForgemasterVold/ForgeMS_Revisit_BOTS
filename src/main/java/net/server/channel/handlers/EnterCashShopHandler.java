/*
	This file is part of the OdinMS Maple Story Server
    Copyright (C) 2008 Patrick Huy <patrick.huy@frz.cc>
                       Matthias Butz <matze@odinms.de>
                       Jan Christian Meyer <vimes@odinms.de>

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License version 3
    as published by the Free Software Foundation. You may not use, modify
    or distribute this program under any other version of the
    GNU Affero General Public License.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <http://www.gnu.org/licenses/>.
*/

package net.server.channel.handlers;

import client.Character;
import client.Client;
import net.AbstractPacketHandler;
import net.packet.InPacket;
import net.server.Server;
import server.maps.MiniDungeonInfo;
import tools.PacketCreator;
import net.packet.Packet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * @author Flav
 */
public class EnterCashShopHandler extends AbstractPacketHandler {
    private static final Logger log = LoggerFactory.getLogger(EnterCashShopHandler.class);
    @Override
    public void handlePacket(InPacket p, Client c) {
        if (!c.tryacquireClient()) return;
        boolean detaching = false;
        try {
            Character mc = c.getPlayer();
            if (mc == null) return;

            if (mc.cannotEnterCashShop()) {
                c.sendPacket(PacketCreator.enableActions());
                return;
            }

            if (mc.getEventInstance() != null) {
                c.sendPacket(PacketCreator.serverNotice(5, "Entering Cash Shop or MTS are disabled when registered on an event."));
                c.sendPacket(PacketCreator.enableActions());
                return;
            }

            if (MiniDungeonInfo.isDungeonMap(mc.getMapId())) {
                c.sendPacket(PacketCreator.serverNotice(5, "Changing channels or entering Cash Shop or MTS are disabled when inside a Mini-Dungeon."));
                c.sendPacket(PacketCreator.enableActions());
                return;
            }

            if (mc.getCashShop().isOpened()) {
                return;
            }

            // Finish packet construction before changing map/world state.
            Packet open = PacketCreator.openCashShop(c, false);
            Packet inventory = PacketCreator.showCashInventory(c);
            Packet gifts = PacketCreator.showGifts(mc.getCashShop().loadGifts());
            Packet wishlist = PacketCreator.showWishList(mc, false);
            Packet balances = PacketCreator.showCash(mc);

            mc.closePlayerInteractions();
            mc.closePartySearchInteractions();

            mc.unregisterChairBuff();
            Server.getInstance().getPlayerBuffStorage().addBuffsToStorage(mc.getId(), mc.getAllBuffs());
            Server.getInstance().getPlayerBuffStorage().addDiseasesToStorage(mc.getId(), mc.getAllDiseases());
            mc.notifyMapTransferToPartner(-1);
            mc.removeIncomingInvites();
            mc.cancelAllBuffs(true);
            mc.cancelAllDebuffs();
            mc.cancelBuffExpireTask();
            mc.cancelDiseaseExpireTask();
            mc.cancelSkillCooldownTask();
            mc.cancelExpirationTask();

            mc.forfeitExpirableQuests();
            mc.cancelQuestExpirationTask();

            // Other clients must remove the old avatar before this client
            // receives its Cash Shop scene. A later send/save failure cannot
            // leave the player visible in the old map.
            detaching = true;
            mc.getMap().removePlayer(mc);
            c.getChannelServer().removePlayer(mc);
            mc.setAwayFromChannelWorld();
            mc.getCashShop().open(true);
            c.sendPacket(open);
            c.sendPacket(inventory);
            c.sendPacket(gifts);
            c.sendPacket(wishlist);
            c.sendPacket(balances);
            mc.saveCharToDB();
        } catch (Exception e) {
            log.error("Cash Shop transition failed for account {} (detaching={})", c.getAccID(), detaching, e);
            if (detaching) c.disconnect(false, true);
            else c.sendPacket(PacketCreator.enableActions());
        } finally {
            c.releaseClient();
        }
    }
}
