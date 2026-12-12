/**
 * @author: Eric
 * @author: Ronan
 * @npc: Red Sign
 * @map: 101st Floor Eos Tower (221024500)
 * @func: Ludi PQ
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
            em = cm.getEventManager("LudiPQ");
            if (em == null) {
                cm.sendOk("The Ludibrium PQ has encountered an error.");
                cm.dispose();
                return;
            }

            cm.sendYesNo("#e#b<Party Quest: Dimensional Schism>#k#n\r\n\r\nWould you like to enter the Ludibrium Party Quest? You may enter at any level, either solo or with your party.");
        } else if (status == 1) {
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
                    cm.sendOk("Your party must have 1 to 6 members on this map. Any level is welcome.");
                }
            }
            cm.dispose();
        }
    }
}
