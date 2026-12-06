package com.hfstudio.minopp.render;

import java.util.UUID;

public class HandFanVisibility {
    public static final HandFanVisibility LOCAL = new HandFanVisibility();
    private long game, until;
    private UUID bearer;

    public void hide(long game, UUID bearer, long now) {
        this.game = game;
        this.bearer = bearer;
        until = now + TableHandMotion.DURATION_MS;
    }

    public boolean hidden(long game, UUID bearer, long now) {
        if (now >= until) clear();
        return this.game == game && this.bearer != null && this.bearer.equals(bearer);
    }

    public void clear() {
        game = until = 0;
        bearer = null;
    }
}
