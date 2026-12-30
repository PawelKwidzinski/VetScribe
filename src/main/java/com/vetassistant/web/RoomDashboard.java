package com.vetassistant.web;

import com.vetassistant.session.rooms.RoomStatus;
import java.util.List;

/** Volatile dashboard response; room order is stable for the three Gabinet cards. */
public record RoomDashboard(List<RoomStatus> rooms) {
    public RoomDashboard {
        rooms = List.copyOf(rooms);
    }
}
