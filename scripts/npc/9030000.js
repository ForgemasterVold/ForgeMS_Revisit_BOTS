/*
	This file is part of the OdinMS Maple Story Server
    Copyright (C) 2008 Patrick Huy <patrick.huy@frz.cc>
		       Matthias Butz <matze@odinms.de>
		       Jan Christian Meyer <vimes@odinms.de>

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
/*
 * ForgeMS Fredrick (9030000)
 *
 * Fredrick remains the normal hired-merchant retrieval NPC, and is also the
 * single router for ForgeMS equipment shops. Inventories live in SQL
 * migration 154; this script intentionally contains no item catalog.
 */

var status = -1;
var forgeShopIds = [
    9201400, // Scrolls (existing command-compatible ID)
    9201300, // Common Equipment (existing command-compatible ID)
    9901001, // Warrior
    9901002, // Thief
    9901003, // Bowman
    9901004, // Mage
    9901005, // Pirate
    9901006, // Aran
    9901007, // All Weapons
    9901008  // Accessories (belts intentionally excluded)
];
var forgeShopNames = [
    "Scrolls",
    "Common Equipment",
    "Warrior",
    "Thief",
    "Bowman",
    "Mage",
    "Pirate",
    "Aran",
    "All Weapons",
    "Accessories"
];

function start() {
    status = -1;
    action(1, 0, 0);
}

function action(mode, type, selection) {
    if (mode !== 1) {
        cm.dispose();
        return;
    }

    status++;
    if (status === 0) {
        var canRetrieve = !cm.hasMerchant() && cm.hasMerchantItems();
        var message = "#eChoose your forge.#n\r\n\r\n";
        if (canRetrieve) {
            message += "#L0#Retrieve my stored hired-merchant items#l\r\n\r\n";
        }
        for (var i = 0; i < forgeShopNames.length; i++) {
            var menuSelection = canRetrieve ? i + 1 : i;
            message += "#L" + menuSelection + "#" + forgeShopNames[i] + "#l\r\n";
        }
        cm.sendSimple(message);
        return;
    }

    var retrieveAvailable = !cm.hasMerchant() && cm.hasMerchantItems();
    if (retrieveAvailable && selection === 0) {
        cm.showFredrick();
        cm.dispose();
        return;
    }

    var shopIndex = retrieveAvailable ? selection - 1 : selection;
    if (shopIndex < 0 || shopIndex >= forgeShopIds.length) {
        cm.dispose();
        return;
    }

    // openShopNPC delegates to ShopFactory, so every Fredrick menu entry
    // resolves to the same SQL-backed shop used by its command/ID.
    cm.openShopNPC(forgeShopIds[shopIndex]);
    cm.dispose();
}
