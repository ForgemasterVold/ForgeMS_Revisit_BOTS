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
package server.maps;

import client.Character;
import config.YamlConfig;
import net.server.services.task.channel.OverallService;
import net.server.services.type.ChannelServices;
import server.maps.DoorObject;
import server.maps.MapleMap;
import server.maps.Portal;
import tools.Pair;

import java.awt.*;
import java.util.Collection;

/**
 * @author Matze
 * @author Ronan
 */
public class Door {
    private int ownerId;
    private server.maps.MapleMap town;
    private Portal townPortal;
    private final server.maps.MapleMap target;
    private Pair<String, Integer> posStatus = null;
    private long deployTime;
    private boolean active;

    private server.maps.DoorObject townDoor;
    private server.maps.DoorObject areaDoor;

    public Door(Character owner, Point targetPosition) {
        this.ownerId = owner.getId();
        this.target = owner.getMap();

        if (target.canDeployDoor(targetPosition)) {
            if (YamlConfig.config.server.USE_ENFORCE_MDOOR_POSITION) {
                posStatus = target.getDoorPositionStatus(targetPosition);
            }

            if (posStatus == null) {
                this.town = this.target.getReturnMap();
                this.townPortal = getTownDoorPortal(owner.getDoorSlot());
                this.deployTime = System.currentTimeMillis();
                this.active = true;

                if (townPortal != null) {
                    this.areaDoor = new server.maps.DoorObject(ownerId, town, target, townPortal.getId(), targetPosition, townPortal.getPosition());
                    this.townDoor = new server.maps.DoorObject(ownerId, target, town, -1, townPortal.getPosition(), targetPosition);

                    this.areaDoor.setPairOid(this.townDoor.getObjectId());
                    this.townDoor.setPairOid(this.areaDoor.getObjectId());
                } else {
                    this.ownerId = -1;
                }
            } else {
                this.ownerId = -3;
            }
        } else {
            this.ownerId = -2;
        }
    }

    public void updateDoorPortal(Character owner) {
        int slot = owner.fetchDoorSlot();

        Portal nextTownPortal = getTownDoorPortal(slot);
        if (nextTownPortal != null) {
            townPortal = nextTownPortal;
            areaDoor.update(nextTownPortal.getId(), nextTownPortal.getPosition());
        }
    }

    private void broadcastRemoveDoor(Character owner) {
        server.maps.DoorObject areaDoor = this.getAreaDoor();
        server.maps.DoorObject townDoor = this.getTownDoor();

        server.maps.MapleMap target = this.getTarget();
        server.maps.MapleMap town = this.getTown();

        Collection<Character> targetChars = target.getCharacters();
        Collection<Character> townChars = town.getCharacters();

        target.removeMapObject(areaDoor);
        town.removeMapObject(townDoor);

        for (Character chr : targetChars) {
            areaDoor.sendDestroyData(chr.getClient());
            chr.removeVisibleMapObject(areaDoor);
        }

        for (Character chr : townChars) {
            townDoor.sendDestroyData(chr.getClient());
            chr.removeVisibleMapObject(townDoor);
        }

        owner.removePartyDoor(false);

        if (this.getTownPortal().getId() == 0x80) {
            for (Character chr : townChars) {
                Door door = chr.getMainTownDoor();
                if (door != null) {
                    townDoor.sendSpawnData(chr.getClient());
                    chr.addVisibleMapObject(townDoor);
                }
            }
        }
    }

    public static void attemptRemoveDoor(final Character owner) {
        final Door destroyDoor = owner.getPlayerDoor();
        if (destroyDoor != null && destroyDoor.dispose()) {
            long effectTimeLeft = 3000 - destroyDoor.getElapsedDeployTime();   // portal deployment effect duration
            if (effectTimeLeft > 0) {
                server.maps.MapleMap town = destroyDoor.getTown();

                OverallService service = (OverallService) town.getChannelServer().getServiceAccess(ChannelServices.OVERALL);
                service.registerOverallAction(town.getId(), () -> {
                    destroyDoor.broadcastRemoveDoor(owner);   // thanks BHB88 for noticing doors crashing players when instantly cancelling buff
                }, effectTimeLeft);
            } else {
                destroyDoor.broadcastRemoveDoor(owner);
            }
        }
    }

    private Portal getTownDoorPortal(int doorid) {
        return town.getDoorPortal(doorid);
    }

    public int getOwnerId() {
        return ownerId;
    }

    public server.maps.DoorObject getTownDoor() {
        return townDoor;
    }

    public DoorObject getAreaDoor() {
        return areaDoor;
    }

    public server.maps.MapleMap getTown() {
        return town;
    }

    public Portal getTownPortal() {
        return townPortal;
    }

    public MapleMap getTarget() {
        return target;
    }

    public Pair<String, Integer> getDoorStatus() {
        return posStatus;
    }

    public long getElapsedDeployTime() {
        return System.currentTimeMillis() - deployTime;
    }

    private boolean dispose() {
        if (active) {
            active = false;
            return true;
        } else {
            return false;
        }
    }

    public boolean isActive() {
        return active;
    }
}
