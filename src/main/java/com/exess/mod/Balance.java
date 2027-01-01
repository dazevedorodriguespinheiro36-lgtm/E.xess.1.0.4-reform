package com.exess.mod;

/** Numeros do mod. Mude aqui para deixar mais facil ou mais dificil. (20 ticks = 1 segundo) */
public final class Balance {
    private Balance() {}

    public static final boolean SHOW_LOAD_MESSAGE = false;
    public static final int CHECK_INTERVAL = 100;
    /** Duracao dos "teleportes" das pecas (rapidos). */
    public static final int TP_TICKS = 2;

    // ---------------- controle global de spawn (Overworld)
    public static final int MAX_PIECES_PER_NIGHT = 2;
    public static final int MIN_GAP_TICKS = 6000;          // 5 minutos entre aparicoes
    public static final float PIECE_CHANCE = 0.008f;       // chance por checagem, quando a peca ja pode aparecer

    // ---------------- Peao (mensageiro): raro, dia ou noite
    public static final float PAWN_CHANCE = 0.003f;
    public static final int PAWN_LIFETIME = 3600;
    public static final double PAWN_LOOK_RANGE = 48.0;
    public static final float PAWN_QUEEN_CHANCE = 0.65f;   // frente = Rainha; tras = Rei
    public static final int PAWN_VANISH_AFTER = 60;

    // ---------------- Rainha Preta
    public static final int QUEEN_WAIT_MIN = 2400;         // depois do Peao: 2 a 3 minutos
    public static final int QUEEN_WAIT_RANDOM = 1200;
    public static final int QUEEN_LIFETIME = 1000;         // 50 segundos
    public static final int QUEEN_AFTER_PAWN_DAYS = 2;
    public static final int QUEEN_GAP_MIN = 5;
    public static final int QUEEN_GAP_MAX = 7;
    public static final double QUEEN_KILL_RADIUS = 3.5;
    public static final int QUEEN_MOVE_MAX = 9;
    public static final int QUEEN_MOVE_INTERVAL = 30;

    // ---------------- Cavalo
    public static final int KNIGHT_DAY = 3;
    public static final int KNIGHT_GAP_MIN = 3;
    public static final int KNIGHT_GAP_MAX = 5;
    public static final int KNIGHT_DIST_MIN = 15;
    public static final int KNIGHT_DIST_MAX = 25;
    public static final int KNIGHT_LIFETIME = 600;         // 30 segundos
    public static final float KNIGHT_DAMAGE = 8.0f;

    // ---------------- Rei (silhueta)
    public static final int KING_DAY = 9;
    public static final int KING_GAP_MIN = 7;
    public static final int KING_GAP_MAX = 10;
    public static final int KING_DIST_MIN = 20;
    public static final int KING_DIST_MAX = 35;
    public static final int KING_LIFETIME = 3600;

    // ---------------- Bispo
    public static final int BISHOP_DAY = 12;
    public static final int BISHOP_GAP_MIN = 8;
    public static final int BISHOP_GAP_MAX = 12;
    public static final int BISHOP_DIST_MIN = 20;
    public static final int BISHOP_DIST_MAX = 35;
    public static final int BISHOP_LIFETIME = 4800;
    public static final int BISHOP_MOVE_MAX = 12;

    // ---------------- Torre
    public static final int ROOK_DAY = 15;
    public static final int ROOK_GAP_MIN = 10;
    public static final int ROOK_GAP_MAX = 15;
    public static final int ROOK_DIST_MIN = 25;
    public static final int ROOK_DIST_MAX = 40;
    /** Seguranca: a Torre some sozinha depois disso, para nao travar o sistema de spawn. */
    public static final int ROOK_MAX_LIFE = 12000;
    public static final double ROOK_LOOK_RANGE = 9.0;
    public static final int ROOK_MOVE_MAX = 9;
    public static final int ROOK_MOVE_INTERVAL = 40;

    // ---------------- Rainha Branca (leva o jogador para a dimensao Levy Evil e de volta)
    public static final int WQ_DAY = 15;
    public static final int WQ_GAP_MIN = 7;
    public static final int WQ_GAP_MAX = 10;
    public static final int WQ_DIST_MIN = 15;
    public static final int WQ_DIST_MAX = 25;
    public static final int WQ_LIFETIME = 1800;
    public static final int WQ_BLIND_TICKS = 100;
    public static final int WQ_TELEPORT_AFTER = 60;

    // ---------------- Mittens (normal): evento a cada 5 dias
    public static final int MITTENS_JOIN_DELAY = 1200;
    public static final int MITTENS_LIFETIME = 1200;
    public static final int MITTENS_EVENT_DAYS = 5;
    public static final int MITTENS_WAIT_TICKS = 1000;
    public static final float MITTENS_ENTRANCE_EMPTY = 0.4f;
    public static final int MITTENS_LOOK_BLIND_TICKS = 100;
    public static final int MITTENS_LOOK_NIGHTMARE_TICKS = 100;
    public static final long MITTENS_RECENT_DIG_TICKS = 600L;

    // ---------------- Mittens Nightmare
    public static final float NIGHTMARE_CAT_CHANCE = 0.008f;
    public static final int NIGHTMARE_CAT_COOLDOWN = 9000;
    public static final int NIGHTMARE_CAT_LIFETIME = 2400;
    public static final int NIGHTMARE_CAT_BLIND_TICKS = 100;

    // ---------------- Sons e sustos (Overworld)
    public static final int CAVE_SOUND_EVERY_DAYS = 2;
    public static final float CAVE_SOUND_CHANCE = 0.04f;
    public static final float PIECE_SOUND_CHANCE = 0.04f;
    public static final float DOOR_CHANCE = 0.015f;
    public static final int DOOR_COOLDOWN = 3600;
    public static final float SILENCE_CHANCE = 0.01f;
    public static final int SILENCE_COOLDOWN = 6000;
    public static final int SILENCE_TICKS = 400;
    public static final int SILENCE_PIECE_AFTER = 160;

    // ---------------- Dimensao Levy Evil
    public static final int LEVY_FIRST_DELAY = 6000;       // Levy Evil: so depois de 5 minutos
    public static final int LEVY_GAP_MIN = 9600;           // depois: de 8 a 15 minutos
    public static final int LEVY_GAP_RANDOM = 8400;
    public static final float LEVY_SPAWN_CHANCE = 0.6f;    // nem toda tentativa gera o Levy Evil
    public static final int LEVY_WQ_DELAY = 24000;         // Rainha Branca volta a aparecer apos 20 min la dentro
    public static final float LEVY_WQ_CHANCE = 0.02f;
    public static final int LEVY_STRUCTURE_RADIUS = 5;     // chunks em volta do jogador
    public static final int LEVY_STRUCTURE_RARITY = 40;    // 1 estrutura a cada ~40 chunks
    public static final float LEVY_SILHOUETTE_CHANCE = 0.006f;
    public static final float LEVY_NEAR_SOUND_CHANCE = 0.012f;
    public static final float LEVY_RUMBLE_CHANCE = 0.01f;
    public static final float LEVY_MARKER_CHANCE = 0.005f;
    public static final float LEVY_SHIFT_CHANCE = 0.004f;

    // ---------------- Fase final do Gato (dia 20)
    public static final int CAT_ACTIVE_DAY = 20;
    public static final float CAT_EVENT_CHANCE = 0.05f;
    public static final int HOLE_DEPTH = 48;

    // ---------------- Radar
    public static final double RADAR_RANGE = 160.0;
}
