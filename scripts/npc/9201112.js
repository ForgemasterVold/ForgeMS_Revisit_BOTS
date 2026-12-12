var status = -1;

function forgeNormalStart() {
    forgeNormalAction(1, 0, 0);
}

function forgeNormalAction(mode, type, selection) {
    if (mode == -1) {
        cm.dispose();
    } else {
        if (status == 1 && mode == 0) {
            cm.dispose();
            return;
        }

        if (mode == 1) {
            status++;
        } else {
            status--;
        }
        var eim = cm.getEventInstance();
        if (eim == null) {
            cm.sendNext("The event isn't started...");
            cm.dispose();
            return;
        }
        switch (cm.getPlayer().getMapId()) {
            case 610030100:
                if (status == 0) {
                    cm.sendNext("Agh, you have made it in. Let me tell you real quick: they've caught us already. Master Guardians are about to come here in about a minute. We'd better hurry.");
                } else if (status == 1) {
                    cm.sendNext("The portal to the Twisted Masters is busted. We have to find an alternate way, one that will take us through many death traps.");
                } else if (status == 2) {
                    cm.sendNext("You can find the portal somewhere around here... you'd better find it, quick. I'll catch up.");
                    cm.dispose();
                }
                break;
            case 610030200:
                if (status == 0) {
                    cm.sendNext("That was a success! Now, for this path, I do believe we need one of every Adventurer class to get past.");
                } else if (status == 1) {
                    cm.sendNext("They need to use their skills on each of these things called Sigils. Once all five have been done, we can get past.");
                    cm.dispose();
                }
                break;
            case 610030300:
                if (status == 0) {
                    cm.sendNext("Now what we have here are more Sigils. At least five Adventurers have to climb to the very top and go through the portal. Stay aware though: not every wall or ground on this map is what it seems to be, so tread lightly!");
                } else if (status == 1) {
                    cm.sendNext("Oh, and beware of these death traps: Menhirs. They really pack a punch. Good luck.");
                    cm.dispose();
                }
                break;
            case 610030400:
                if (status == 0) {
                    cm.sendNext("Now what we have here are more Sigils. However, some of them don't work. Here all jobs must fill their roles, as at least one of these Sigils are activated by their job skills, however there can be more than one per job, so be sure to test them all.");
                } else if (status == 1) {
                    cm.sendNext("These Stirges will get in your way, but they're merely a distraction. To get rid of them, get five adventurers to stand on the middle-left platform simultaneously. To pass, try every one of these Sigils until they work.");
                    cm.dispose();
                }
                break;
            case 610030500:
                if (status == 0) {
                    cm.sendNext("Surprised you made it this far! What you see here is the statue of Crimsonwood Keep, but without any of it's weapons.");
                } else if (status == 1) {
                    cm.sendNext("There are five rooms, marked by a statue near each of them, around the statue.");
                } else if (status == 2) {
                    cm.sendNext("I suspect that each of these rooms have one of the statue's five weapons.");
                } else if (status == 3) {
                    cm.sendNext("Bring back the weapons and restore them to the Relic of Mastery!");
                    cm.dispose();
                }
                break;
            case 610030700:
                cm.sendNext("That was some good work out there! This leads the way to the Twisted Masters' Armory.");
                cm.dispose();
                break;
        }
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
case 610030200: return {map:610030200,required:6,count:10,mob:9300005,cleared:function(e){return e.getIntProperty("glpq2")>=5;},clear:function(e){e.setProperty("glpq2","5");e.showClearEffect(610030200,"2pt",2);e.giveEventPlayersStageReward(2);}};
case 610030300: return {map:610030300,required:6,count:10,mob:9300005,cleared:function(e){return e.getIntProperty("glpq3")>=5;},clear:function(e){e.setProperty("glpq3","5");}};
case 610030400: return {map:610030400,required:6,count:12,mob:9300005,cleared:function(e){return e.getIntProperty("glpq4")>=5;},clear:function(e){e.setProperty("glpq4","5");e.showClearEffect(610030400,"4pt",2);e.giveEventPlayersStageReward(4);}};
case 610030500: return {map:610030500,required:6,count:20,mob:9300005,cleared:function(e){return e.getIntProperty("glpq5")>=5;},clear:function(e){e.setProperty("glpq5","5");e.showClearEffect(610030500,"5pt",2);e.giveEventPlayersStageReward(5);}};
default:return null; } }
