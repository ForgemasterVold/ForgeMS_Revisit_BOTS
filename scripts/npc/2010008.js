// Both emblem artwork and its border/background are free for the guild leader.
function start() {
    if(cm.getPlayer().getGuildId()>0 && cm.getPlayer().getGuildRank()===1) {
        cm.getPlayer().genericGuildMessage(17);
    } else cm.sendOk("Only your guild leader can change the emblem and border. Both are free.");
    cm.dispose();
}
function action(mode,type,selection){cm.dispose();}
