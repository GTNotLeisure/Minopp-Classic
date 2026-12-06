package com.hfstudio.minopp.effect;

public record SeatActionTakenEffectEvent() implements EffectEvent {
    @Override
    public Type<SeatActionTakenEffectEvent> type() {
        return EffectEvents.SEAT_ACTION_TAKEN;
    }

    @Override
    public void encode(EffectBuffer buffer) {
    }

    public static SeatActionTakenEffectEvent decode(EffectBuffer buffer) {
        return new SeatActionTakenEffectEvent();
    }

    @Override
    public void summonClient(ClientContext context) {
        context.seatAction();
    }
}
