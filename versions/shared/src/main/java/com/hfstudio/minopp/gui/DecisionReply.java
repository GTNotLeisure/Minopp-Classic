package com.hfstudio.minopp.gui;

import java.util.UUID;

public record DecisionReply(UUID decision, int[] answers, UUID target) {
    public DecisionReply {
        answers = answers.clone();
    }

    @Override
    public int[] answers() {
        return answers.clone();
    }
}
