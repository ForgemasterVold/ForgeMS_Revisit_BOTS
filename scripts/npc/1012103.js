/*
 * Natalie / ForgeMS Hrothgar dispatch.
 *
 * 1012103 is the client-backed v83 NPC asset used by Natalie in Henesys. The
 * server spawner uses Natalie in FM18-FM22 and the repurposed Henesys salon.
 * Both locations open the same boss menu. Other deliberately placed copies
 * keep the existing server compatibility check.
 */
var ForgeFmBossSpawnerService = Java.type('server.maps.fmboss.ForgeFmBossSpawnerService');

var status = 0;
var beauty = 0;
var hairprice = 1000000;
var haircolorprice = 1000000;
var mhair_v = Array(30060, 30140, 30200, 30210, 30310, 33040, 33100);
var fhair_v = Array(31150, 31300, 31350, 31700, 31740, 34050, 34110);
var hairnew = Array();
var haircolor = Array();
var bossMode = false;
var bossSelection = -1;
var bossPage = 0;

function start() {
    status = -1;
    bossMode = ForgeFmBossSpawnerService.isCompatibleMap(cm.getPlayer().getMap());
    action(1, 0, 0);
}

function pushIfItemExists(array, itemid) {
    if ((itemid = cm.getCosmeticItem(itemid)) != -1 && !cm.isCosmeticEquipped(itemid)) {
        array.push(itemid);
    }
}

function bossAction(mode, type, selection) {
    if (mode <= 0) {
        cm.dispose();
        return;
    }

    status++;
    if (status === 0) {
        cm.sendSimple(ForgeFmBossSpawnerService.menuPageText(cm.getPlayer().getMap(), bossPage));
    } else if (status === 1) {
        if (selection == 10000 || selection == 10001) {
            bossPage = Math.max(0, Math.min(ForgeFmBossSpawnerService.menuPageCount()-1,
                    bossPage + (selection == 10000 ? 1 : -1)));
            status = 0;
            cm.sendSimple(ForgeFmBossSpawnerService.menuPageText(cm.getPlayer().getMap(), bossPage));
            return;
        }
        bossSelection = selection;
        var remaining = ForgeFmBossSpawnerService.remainingCapacity(cm.getPlayer().getMap(), bossSelection);
        if (remaining <= 0) {
            cm.sendOk("This boss has reached its room limit of 15. Defeat one before summoning another.");
            cm.dispose();
            return;
        }
        cm.sendGetNumber("How many would you like to summon? You can add up to #b" + remaining
                + "#k of this boss. Each boss type has its own limit of 15 active spawns per room.", 1, 1, remaining);
    } else if (status === 2) {
        cm.sendOk(ForgeFmBossSpawnerService.summon(cm.getPlayer(), bossSelection, selection));
        cm.dispose();
    }
}

function action(mode, type, selection) {
    if (bossMode) {
        bossAction(mode, type, selection);
        return;
    }

    if (mode < 1) {
        cm.dispose();
        return;
    }

    status++;
    if (status == 0) {
        cm.sendSimple("I'm the head of this hair salon. If you have a #b#t5150001##k or a #b#t5151001##k allow me to take care of your hairdo. Please choose the one you want.\r\n#L1#Haircut: #i5150001##t5150001##l\r\n#L2#Dye your hair: #i5151001##t5151001##l");
    } else if (status == 1) {
        if (selection == 1) {
            beauty = 1;
            hairnew = Array();
            if (cm.getPlayer().getGender() == 0) {
                for (var i = 0; i < mhair_v.length; i++) {
                    pushIfItemExists(hairnew, mhair_v[i] + parseInt(cm.getPlayer().getHair() % 10));
                }
            }
            if (cm.getPlayer().getGender() == 1) {
                for (var i = 0; i < fhair_v.length; i++) {
                    pushIfItemExists(hairnew, fhair_v[i] + parseInt(cm.getPlayer().getHair() % 10));
                }
            }
            cm.sendStyle("I can totally change up your hairstyle and make it look so good. Why don't you change it up a bit? If you have #b#t5150001##k I'll change it for you. Choose the one to your liking~.", hairnew);
        } else if (selection == 2) {
            beauty = 2;
            haircolor = Array();
            var current = parseInt(cm.getPlayer().getHair() / 10) * 10;
            for (var i = 0; i < 8; i++) {
                pushIfItemExists(haircolor, current + i);
            }
            cm.sendStyle("I can totally change your haircolor and make it look so good. Why don't you change it up a bit? With #b#t5151001##k I'll change it for you. Choose the one to your liking.", haircolor);
        }
    } else if (status == 2) {
        cm.dispose();
        if (beauty == 1) {
            if (cm.haveItem(5420002)) {
                cm.setHair(hairnew[selection]);
                cm.sendOk("Enjoy your new and improved hairstyle!");
            } else if (cm.haveItem(5150001)) {
                cm.gainItem(5150001, -1);
                cm.setHair(hairnew[selection]);
                cm.sendOk("Enjoy your new and improved hairstyle!");
            } else {
                cm.sendOk("Hmmm...it looks like you don't have our designated coupon...I'm afraid I can't give you a haircut without it. I'm sorry...");
            }
        }
        if (beauty == 2) {
            if (cm.haveItem(5151001)) {
                cm.gainItem(5151001, -1);
                cm.setHair(haircolor[selection]);
                cm.sendOk("Enjoy your new and improved haircolor!");
            } else {
                cm.sendOk("Hmmm...it looks like you don't have our designated coupon...I'm afraid I can't dye your hair without it. I'm sorry...");
            }
        }
        if (beauty == 0) {
            if (selection == 0 && cm.getMeso() >= hairprice) {
                cm.gainMeso(-hairprice);
                cm.gainItem(5150001, 1);
                cm.sendOk("Enjoy!");
            } else if (selection == 1 && cm.getMeso() >= haircolorprice) {
                cm.gainMeso(-haircolorprice);
                cm.gainItem(5151001, 1);
                cm.sendOk("Enjoy!");
            } else {
                cm.sendOk("You don't have enough mesos to buy a coupon!");
            }
        }
    }
}
