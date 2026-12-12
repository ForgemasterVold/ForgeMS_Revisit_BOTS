// ForgeMS: solo creation, paid capacity, free emblem and border editing.
var GuildService=Java.type('net.server.guild.ForgeGuildService');
var Guild=Java.type('net.server.guild.Guild');
var step=0;
var choice=-1;
function start() {
    cm.sendSimple("Guild services\r\n#b#L0#Create a guild ("+GuildService.creationFee()+" mesos)#l\r\n#L2#Buy more member slots#l\r\n#L3#Change emblem and border (free)#l\r\n#L1#Disband my guild#l");
}
function leader() {return cm.getPlayer().getGuildId()>0 && cm.getPlayer().getGuildRank()==1;}
function finish(message) {cm.sendOk(message);cm.dispose();}
function action(mode,type,selection) {
    if(mode!==1){cm.dispose();return;}
    if(step===0) {
        choice=selection;step=1;
        if(choice===0) {
            if(cm.getPlayer().getGuildId()>0){finish("Leave your current guild before creating another one.");return;}
            cm.sendGetText("Creating your guild costs #b"+GuildService.creationFee()+" mesos#k. No party or cofounders are needed.\r\nEnter your guild name (1-12 client-supported bytes). Letters, numbers, spaces and punctuation are welcome. Press OK to pay and create it.");
        } else if(!leader()) {
            finish("Only your guild leader can use this service.");
        } else if(choice===2) {
            var capacity=cm.getPlayer().getGuild().getCapacity();
            if(capacity>=100){finish("Your guild already has 100 member slots.");return;}
            cm.sendYesNo("Increase capacity from #b"+capacity+"#k to #b"+Math.min(100,capacity+5)+"#k members for #b"+Guild.getIncreaseGuildCost(capacity)+" mesos#k?");
        } else if(choice===3) {
            cm.getPlayer().genericGuildMessage(17);cm.dispose();
        } else if(choice===1) {
            cm.sendYesNo("Disband your guild? This permanently removes the guild and its GP.");
        } else {cm.dispose();}
    } else if(step===1) {
        step=2;
        if(choice===0)finish(cm.createForgeGuild(cm.getText()));
        else if(choice===2)finish(cm.expandForgeGuild());
        else if(choice===1 && leader()){cm.getPlayer().disbandGuild();cm.dispose();}
        else cm.dispose();
    } else cm.dispose();
}
