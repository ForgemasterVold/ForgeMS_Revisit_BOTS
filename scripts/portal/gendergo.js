function enter(pi) {
    var soloEvent = pi.getEventInstance();
    if (soloEvent != null && soloEvent.getPlayerCount() > 0 && soloEvent.getPlayerCount() < 6 && pi.getMapId() == 670010200) {
        pi.playPortalSound();
        pi.warp(pi.getMapId(), pi.getPortal().getName() == "female00" ? "female01" : "male01");
        return true;
    }
    var map = pi.getPlayer().getMap();
    if (pi.getPortal().getName() == "female00") {
        if (pi.getPlayer().getGender() == 1) {
            pi.playPortalSound();
            pi.warp(map.getId(), "female01");
            return true;
        } else {
            pi.message("This portal leads to the girls' area, try the portal at the other side.");
            return false;
        }
    } else {
        if (pi.getPlayer().getGender() == 0) {
            pi.playPortalSound();
            pi.warp(map.getId(), "male01");
            return true;
        } else {
            pi.message("This portal leads to the boys' area, try the portal at the other side.");
            return false;
        }
    }
}