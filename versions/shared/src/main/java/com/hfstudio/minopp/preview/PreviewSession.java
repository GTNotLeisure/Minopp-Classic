package com.hfstudio.minopp.preview;

public class PreviewSession {
    public enum Stage {
        BUILD, SEAT, START, PLAY
    }

    public interface Host {
        void setup();

        boolean tableReady();

        void seat();

        void configureTeams();

        int players();

        void start(String mode);

        boolean hasGame();

        void play(int ticks);
    }

    private final PreviewOptions options;
    private Stage stage = Stage.BUILD;
    private int ticks;
    private int mode;
    private boolean teamsConfigured;

    public PreviewSession(PreviewOptions options) {
        this.options = options;
        mode = Math.max(0, PreviewOptions.MODES.indexOf(options.mode()));
    }

    public void tick(Host host) {
        ticks++;
        switch (stage) {
            case BUILD -> {
                if (ticks < 40) return;
                host.setup();
                stage = Stage.SEAT;
                ticks = 0;
            }
            case SEAT -> {
                if (ticks < 30 || !host.tableReady()) return;
                host.seat();
                stage = Stage.START;
                ticks = 0;
            }
            case START -> {
                if (ticks < 30 || !host.tableReady()) return;
                if (options.teams() != null) {
                    if (!teamsConfigured) {
                        host.configureTeams();
                        teamsConfigured = true;
                    }
                    return;
                }
                if (host.players() >= options.players() || ticks > 200) {
                    host.start(PreviewOptions.MODES.get(mode));
                    stage = Stage.PLAY;
                    ticks = 0;
                }
            }
            case PLAY -> {
                if (!host.tableReady()) return;
                if (!host.hasGame()) {
                    if (ticks > 100) {
                        mode = (mode + 1) % PreviewOptions.MODES.size();
                        stage = Stage.START;
                        ticks = 25;
                    }
                    return;
                }
                host.play(ticks);
            }
        }
    }
}
