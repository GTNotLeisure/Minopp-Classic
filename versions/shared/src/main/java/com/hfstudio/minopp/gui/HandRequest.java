package com.hfstudio.minopp.gui;

import java.util.UUID;

public record HandRequest(long table, long game, long revision, HandAction action, int card, UUID target,
                          boolean shout, boolean flex) {
}
