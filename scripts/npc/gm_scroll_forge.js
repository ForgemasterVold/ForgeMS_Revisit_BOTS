var Service=Java.type('server.ForgeGmScrollService');
var stage=0,page=0,equipment=null,choices=null,selected=null,scroll=null,quantity=0,remaining=0;
var PAGE=15;
function fail(message){cm.sendOk(String(message));cm.dispose();}
function showEquipment(){
    var text="#eGM Reward Forge#n\r\nChoose equipment (worn or in the player's bag):\r\n";
    for(var i=page*PAGE;i<Math.min(equipment.size(),(page+1)*PAGE);i++){
        var e=equipment.get(i);text+="#L"+i+"##v"+e.item().getItemId()+"# "+e.label()+"#l\r\n";
    }
    if(page>0)text+="#L10001#Previous page#l\r\n";
    if((page+1)*PAGE<equipment.size())text+="#L10000#Next page#l\r\n";
    cm.sendSimple(text);
}
function showScrolls(){
    var text="#eGM Reward Forge#n\r\nChoose one stat scroll type for any equipment.\r\nPerfect GM rewards: no destruction, no slot use, no scroll-item cost.\r\nChaos keeps its normal random stat changes.\r\n";
    for(var i=page*PAGE;i<Math.min(choices.size(),(page+1)*PAGE);i++){
        var s=choices.get(i);text+="#L"+i+"##v"+s.itemId()+"# "+s.name()+"#l\r\n";
    }
    if(page>0)text+="#L10001#Previous page#l\r\n";
    if((page+1)*PAGE<choices.size())text+="#L10000#Next page#l\r\n";
    cm.sendSimple(text);
}
function start(){
    if(cm.getPlayer().gmLevel()<3){fail("Only GM3 or higher can use the reward forge.");return;}
    cm.sendGetText("#eGM Reward Forge#n\r\nEnter the online player's name, or leave blank to use your own equipment.");
}
function action(mode,type,selection){
    if(mode!==1){cm.dispose();return;}
    try {
        if(stage===0){
            equipment=Service.equipment(cm.getPlayer(),cm.getText());
            if(equipment.isEmpty()){fail("That player has no equipment to scroll.");return;}
            stage=1;page=0;showEquipment();
        } else if(stage===1){
            if(selection===10000||selection===10001){page=Math.max(0,Math.min(Math.ceil(equipment.size()/PAGE)-1,page+(selection===10000?1:-1)));showEquipment();return;}
            if(selection<0||selection>=equipment.size()){cm.dispose();return;}
            selected=equipment.get(selection);choices=Service.scrolls(cm.getPlayer(),selected);
            if(choices.isEmpty()){fail("No stat scrolls are available.");return;}
            stage=2;page=0;showScrolls();
        } else if(stage===2){
            if(selection===10000||selection===10001){page=Math.max(0,Math.min(Math.ceil(choices.size()/PAGE)-1,page+(selection===10000?1:-1)));showScrolls();return;}
            if(selection<0||selection>=choices.size()){cm.dispose();return;}
            scroll=choices.get(selection);remaining=9999-selected.item().getLevel();
            if(remaining<1){fail("This equipment has already reached +9999.");return;}stage=3;
            cm.sendGetNumber("How many times should this scroll be applied?\r\nUp to "+remaining+" more applications (maximum +9999). Upgrade slots are preserved. Equipment stats respect the client's existing numeric limits.",1,1,remaining);
        } else if(stage===3){
            if(selection<1||selection>remaining||selection!==Math.floor(selection)){cm.dispose();return;}
            quantity=selection;stage=4;
            cm.sendYesNo("Apply #b"+quantity+" x "+scroll.name()+"#k to #b"+selected.owner().getName()+"'s "+selected.label()+"#k?\r\n\r\nAll applications succeed without destruction. Existing upgrade slots stay unchanged. This is a free, audited GM reward.");
        } else if(stage===4){
            stage=5;fail(Service.apply(cm.getPlayer(),selected,scroll.itemId(),quantity));
        } else cm.dispose();
    } catch(e){fail(e.message||e);}
}
