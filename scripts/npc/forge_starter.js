var state=0;
function menu(){var stage=cm.forgeStarterStage();var text="#eWelcome to ForgeMS!#n\r\nI'm Mai, your first guide here in Maple Road: Dangerous Forest. Hunt #b20 Green Snails, 20 Blue Snails and 20 Red Snails#k here in Dangerous Forest, then bring me #b15 shells of each color#k. I'll exchange them for your #eForgepass#n bus ticket and send you to the Free Market.\r\n";if(stage===0)text+="#L0#Accept the hunt#l\r\n";else if(stage<3)text+=cm.forgeStarterProgress()+"\r\n#L2#Turn in and go to FM#l\r\n";else text+="#L3#Return to the FM#l\r\n";cm.sendSimple(text);}
function start(){menu();}
function action(mode,type,selection){if(mode!==1){state=9;cm.dispose();return;}if(state!==0){cm.dispose();return;}state=9;
 if(selection===0&&cm.forgeStarterStage()===0){cm.forgeStarterBegin();cm.sendOk("The hunt has begun! Talk to me again to enter the snail field. Your kills count after accepting the hunt, and progress survives relogging.");cm.dispose();}
 else if(selection===1&&cm.forgeStarterStage()>0&&cm.forgeStarterStage()<3){cm.dispose();cm.warp(50000,0);}
 else if(selection===2){if(cm.forgeStarterTurnIn()){cm.dispose();cm.forgeStarterTravel();}else{cm.sendOk(cm.forgeStarterProgress()+"\r\nYou also need one free ETC slot for the Forgepass. Nothing is exchanged until everything is ready.");cm.dispose();}}
 else if(selection===3&&cm.forgeStarterStage()>=3){cm.dispose();cm.forgeStarterTravel();}else cm.dispose();
}
