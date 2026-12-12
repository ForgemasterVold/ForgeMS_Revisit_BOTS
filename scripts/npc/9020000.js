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
 * @npc: Lakelis
 * @map: 103000000 - Kerning City
 * @func: Kerning PQ
 */

var status = 0;
var state;
var em = null;

function start() {
    status = -1;
    state = (cm.getMapId() >= 103000800 && cm.getMapId() <= 103000805) ? 1 : 0;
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
            if (state == 1) {
                cm.sendYesNo("Do you wish to abandon this area?");
            } else {
                em = cm.getEventManager("KerningPQ");
                if (em == null) {
                    cm.sendOk("The Kerning PQ has encountered an error.");
                    cm.dispose();
                    return;
                }

                cm.sendYesNo("#e#b<Party Quest: 1st Accompaniment>#k#n\r\n\r\nWould you like to enter the Kerning Party Quest? You may enter at any level, either solo or with your party.");
            }
        } else if (status == 1) {
            if (state == 1) {
                cm.warp(103000000);
                cm.dispose();
            } else {
                if (cm.getParty() == null) {
                    if (!em.startInstance(cm.getPlayer())) {
                        cm.sendOk("Another group is already inside on this channel. Please wait or try another channel.");
                    }
                } else if (!cm.isLeader()) {
                    cm.sendOk("Your party leader must confirm entry for the party, or you can leave the party and enter solo.");
                } else {
                    var eli = em.getEligibleParty(cm.getParty());
                    if (eli.size() > 0) {
                        if (!em.startInstance(cm.getParty(), cm.getPlayer().getMap(), 1)) {
                            cm.sendOk("Another group is already inside on this channel. Please wait or try another channel.");
                        }
                    } else {
                        cm.sendOk("Your party must have 1 to 4 members on this map. Any level is welcome.");
                    }
                }
                cm.dispose();
            }
        }
    }
}
