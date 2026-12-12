/* ForgeMS
 * NPC Script: Commands
 *
 * Displays commands available to the player based on GM level.
 *
 * GM0 - Player
 * GM1 - Honored
 * GM2 - Spark
 * GM3 - Ember
 * GM4 - FlameKeeper
 * GM5 - ForgeKeeper
 * GM6 - HearthKeeper
 */

var status;

var common_heading = "@";
var staff_heading = "!";

var levels = [
    "Player",
    "Honored",
    "Spark",
    "Ember",
    "FlameKeeper",
    "ForgeKeeper",
    "HearthKeeper"
];

var commands;

function loadForgeMSCommands() {
    const CommandsExecutor = Java.type('client.command.CommandsExecutor');
    commands = CommandsExecutor.getInstance().getGmCommands();
}

function start() {
    status = -1;
    loadForgeMSCommands();
    action(1, 0, 0);
}

function action(mode, type, selection) {
    if (mode == -1) {
        cm.dispose();
        return;
    }

    if (mode == 0 && type > 0) {
        cm.dispose();
        return;
    }

    if (mode == 1) {
        status++;
    } else {
        status--;
    }

    if (status == 0) {
        var sendStr = "Select a ForgeMS command category:\r\n\r\n#b";

        for (var i = 0; i <= cm.getPlayer().gmLevel(); i++) {
            sendStr += "#L" + i + "#" + levels[i] + "#l\r\n";
        }

        cm.sendSimple(sendStr);

    } else if (status == 1) {
        if (selection > 6) {
            selection = 6;
        } else if (selection < 0) {
            selection = 0;
        }

        var lvHead = (selection < 2) ? common_heading : staff_heading;

        var lvComm = commands.get(selection).getLeft();
        var lvDesc = commands.get(selection).getRight();

        var sendStr =
            "#eForgeMS - " + levels[selection] + " Commands#n\r\n\r\n";

        for (var i = 0; i < lvComm.size(); i++) {
            sendStr +=
                "  #L" + i + "#" +
                lvHead + lvComm.get(i) +
                " - " + lvDesc.get(i) +
                "#l\r\n";
        }

        cm.sendPrev(sendStr);

    } else {
        cm.dispose();
    }
}