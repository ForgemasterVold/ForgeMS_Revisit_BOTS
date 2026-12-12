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

/* @Author Lerk
 * Armor Statue - Sharenian: Hall of the Knight (990000400)
 * Guild Quest Stage 2 Info
 */

function forgeNormalStart() {
    cm.sendOk("The plaque translates as follows: \r\n\"The knights of Sharenian are proud warriors. Their Longinus Spears are both formidable weapons and the key to the castle's defense: By removing them from their platforms at the highest points of this hall, they block off the entrance from invaders.\"\r\n\r\nSomething seems to be etched in English on the side, barely readable: \r\n\"evil stole spears, chained up behind obstacles. return to top of towers. large spear, grab from higher up.\"\r\n...Obviously whoever figured it out didn't have much time to live. Poor guy.");
    cm.dispose();
}
function forgeNormalAction(mode,type,selection) { cm.dispose(); }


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
case 990000400: return {map:990000400,required:6,count:16,mob:9300005,cleared:function(e){return cm.getMap().getReactorByName("speargate").getState()>=4;},clear:function(e){cm.getMap().getReactorByName("speargate").forceHitReactor(4);e.showClearEffect(false,990000400);cm.getGuild().gainGP(20);}};
default:return null; } }
