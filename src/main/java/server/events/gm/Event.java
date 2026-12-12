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

package server.events.gm;

/**
 * @author kevintjuh93
 */
public class Event {
    private final int mapid;
    private final String name;
    private int limit;

    public Event(int mapid, int limit) {
        this(mapid, limit, "Event");
    }

    public Event(int mapid, int limit, String name) {
        this.mapid = mapid;
        this.limit = limit;
        this.name = name == null || name.isBlank() ? "Event" : name;
    }

    public int getMapId() {
        return mapid;
    }

    public int getLimit() {
        return limit;
    }

    public String getName() {
        return name;
    }

    public void minusLimit() {
        this.limit--;
    }

    public void addLimit() {
        this.limit++;
    }
}
