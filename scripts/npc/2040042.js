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
@	Author : Raz
@       Author : Ronan
@
@	NPC = Sky-Blue Balloon
@	Map = Hidden-Street <Stage 7>
@	NPC MapId = 922010700
@	Function = LPQ - 7 Stage
@
@	Description: You need a ranged person here. The ranged person must kill the three Ratz, and they'll trigger something. What's next is for you to find out! Get me 3 passes!
*/

var status = 0;
var curMap, stage;

function forgeNormalStart() {
    curMap = cm.getMapId();
    stage = Math.floor((curMap - 922010100) / 100) + 1;

    status = -1;
    forgeNormalAction(1, 0, 0);
}

function clearStage(stage, eim, curMap) {
    eim.setProperty(stage + "stageclear", "true");
    eim.showClearEffect(true);

    eim.linkToNextStage(stage, "lpq", curMap);  //opens the portal to the next map
}

function forgeNormalAction(mode, type, selection) {
    if (mode == -1) {
        cm.dispose();
    } else if (mode == 0) {
        cm.dispose();
    } else {
        if (mode == 1) {
            status++;
        } else {
            status--;
        }

        var eim = cm.getPlayer().getEventInstance();

        if (eim.getProperty(stage.toString() + "stageclear") != null) {
            cm.sendNext("Hurry, goto the next stage, the portal is open!");
        } else {
            if (eim.isEventLeader(cm.getPlayer())) {
                var state = eim.getIntProperty("statusStg" + stage);

                if (state == -1) {           // preamble
                    cm.sendOk("Hi. Welcome to the #bstage " + stage + "#k. You need ranged personnel here. They must kill the three Ratz, which will trigger something. What's next is for you to find out! Get me 3 passes!");
                    eim.setProperty("statusStg" + stage, 0);
                } else if (state == 0) {       // check stage completion
                    if (cm.haveItem(4001022, 3)) {
                        cm.sendOk("Good job! You have collected all 3 #b#t4001022#'s.#k");
                        cm.gainItem(4001022, -3);

                        eim.setProperty("statusStg" + stage, 1);
                        clearStage(stage, eim, curMap);
                    } else {
                        cm.sendNext("Sorry you don't have all 3 #b#t4001022#'s.#k");
                    }
                }
            } else {
                cm.sendNext("Please tell your #bParty-Leader#k to come talk to me.");
            }
        }

        cm.dispose();
    }
}

var forgeAssistMenu = null;
function forgeAssistEligible(e,c) { return e != null && e.getPlayerCount()>0 && e.getPlayerCount()<c.required && e.isEventLeader(cm.getPlayer()) && cm.getMapId()==c.map; }
function start() {
 var e=cm.getEventInstance(),c=forgeAssistConfig();
 if(c==null || !forgeAssistEligible(e,c) || c.cleared(e)) { forgeNormalStart(); return; }
 var key="forgeAssist:"+c.map,state=e.getProperty(key+":state");
 if(state=="active") {
  var killed=e.getIntProperty(key+":kills");
  if(killed>=c.count) { e.setProperty(key+":state","claimed"); c.clear(e); cm.sendOk("Assistance completed. Continue using the stage portals."); }
  else {
   var alive=false,it=cm.getMap().getMonsters().iterator(),tag=e.getProperty(key+":tag");
   while(it.hasNext())if(String(it.next().getStats().getName())==String(tag))alive=true;
   if(!alive) { e.setProperty(key+":state","interrupted"); cm.sendOk("The challenge was interrupted. Talk to me to restart it; no stage reward was granted."); }
   else cm.sendOk("Defeat the remaining practice enemies: "+killed+" / "+c.count+" completed. Then talk to me.");
  }
  cm.dispose(); return;
 }
 forgeAssistMenu=c;
 cm.sendSimple("#eSmall-party assistance#n\r\nYou can do the original stage, or defeat "+c.count+" practice enemies here instead of the class/party gate. Main bosses still need to be defeated normally.\r\n#L0#Continue the original stage.#l\r\n#L1#Start the combat alternative.#l");
}
function action(mode,type,selection) {
 if(forgeAssistMenu==null) { forgeNormalAction(mode,type,selection); return; }
 var c=forgeAssistMenu;forgeAssistMenu=null;
 if(mode!=1) { cm.dispose();return; }
 if(selection==0) { forgeNormalStart();return; }
 var e=cm.getEventInstance();
 if(selection!=1 || !forgeAssistEligible(e,c) || c.cleared(e)) { cm.dispose();return; }
 var key="forgeAssist:"+c.map;
 if(e.getProperty(key+":state")=="active" || e.getProperty(key+":state")=="claimed") { cm.dispose();return; }
 var run=Math.max(0,e.getIntProperty(key+":run"))+1,tag="Forge assist "+key+":"+run;
 var factory=Java.type('server.life.LifeFactory'),Point=Java.type('java.awt.Point'),pos=cm.getPlayer().getPosition(),platforms=[];
 try {
  for(var j=0;j<3;j++) {
   var ground=cm.getMap().getGroundBelow(new Point(pos.x+(j-1)*25,pos.y));
   var foothold=cm.getMap().getFootholds().findBelow(new Point(ground.x,ground.y-1));
   if(foothold==null)throw "No platform";
   platforms.push({point:ground,fh:foothold});
  }
 } catch(error) { cm.sendOk("There is no safe platform here. Move onto solid ground and try again.");cm.dispose();return; }
 e.setProperty(key+":run",String(run));e.setProperty(key+":tag",tag);e.setProperty(key+":kills","0");e.setProperty(key+":target",String(c.count));e.setProperty(key+":state","active");
 for(var i=0;i<c.count;i++) {
  var mob=factory.getMonster(c.mob);
  mob.getStats().setExp(0);mob.getStats().setName(tag);mob.disableDrops();
  var ground=platforms[i%3].point,foothold=platforms[i%3].fh;
  mob.setFh(foothold.getId());mob.setCy(ground.y+1);mob.setRx0(Math.min(foothold.getX1(),foothold.getX2()));mob.setRx1(Math.max(foothold.getX1(),foothold.getX2()));
  cm.getMap().spawnMonsterOnGroundBelow(mob,ground);
 }
 cm.sendOk("Defeat these enemies, then talk to me. This alternative grants the usual stage completion; practice enemies have no extra drops or EXP.");cm.dispose();
}

function forgeAssistConfig() { switch(cm.getMapId()) {
case 922010700: return {map:922010700,required:6,count:3,mob:9300010,cleared:function(e){return e.getProperty("7stageclear")!=null;},clear:function(e){cm.removeAll(4001022);e.setProperty("statusStg7","1");clearStage(7,e,922010700);}};
default:return null; } }
