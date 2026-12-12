/*
    This file is part of the HeavenMS MapleStory Server
    Copyleft (L) 2016 - 2019 RonanLana

    This program is free software: you can redistribute it and/or modify
    it under the terms of the GNU Affero General Public License as
    published by the Free Software Foundation version 3 as published by
    the Free Software Foundation. You may not use, modify or distribute
    this program under any other version of the GNU Affero General Public
    License.

    This program is distributed in the hope that it will be useful,
    but WITHOUT ANY WARRANTY; without even the implied warranty of
    MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
    GNU Affero General Public License for more details.

    You should have received a copy of the GNU Affero General Public License
    along with this program.  If not, see <http://www.gnu.org/licenses/>.
*/

/**
 * @author: Ronan
 * @npc: Shuang
 * @map: Victoria Road: Excavation Site<Camp> (101030104)
 * @func: Start Guild PQ
 */

var status = 0;
var em = null;

function start() {
    status = -1;
    action(1, 0, 0);
}

function action(mode, type, selection) {
    if (mode == -1) {
        cm.dispose();
    } else {
        if (mode == 0 && status == 0) {
            cm.dispose();
            return;
        }
        if (mode == 1) {
            status++;
        } else {
            status--;
        }

        if (status == 0) {
            em = cm.getEventManager("GuildQuest");
            if (em == null) {
                cm.sendOk("The Guild Quest has encountered an error.");
                cm.dispose();
                return;
            }

            cm.sendYesNo("#e#b<Guild Quest: Sharenian Ruins>#k#n\r\n\r\nWould you like to enter the Guild Party Quest? You may enter at any level, either solo or with members of your guild.");
        } else if (status == 1) {
            if (cm.getPlayer().getGuildId() <= 0) {
                cm.sendOk("You must belong to a guild because this quest awards Guild Points.");
            } else if (cm.getParty() == null) {
                if (!em.startInstance(cm.getPlayer())) {
                    cm.sendOk("Another guild is already inside on this channel. Please wait or try another channel.");
                }
            } else if (!cm.isLeader()) {
                cm.sendOk("Your party leader must confirm entry for the party, or you can leave the party and enter solo.");
            } else {
                var eli = em.getEligibleParty(cm.getParty());
                if (eli.size() > 0) {
                    if (!em.startInstance(cm.getParty(), cm.getPlayer().getMap(), 1)) {
                        cm.sendOk("Another guild is already inside on this channel. Please wait or try another channel.");
                    }
                } else {
                    cm.sendOk("Your party must have 1 to 30 members of the same guild on this map. Any level is welcome.");
                }
            }
            cm.dispose();
        }
    }
}
