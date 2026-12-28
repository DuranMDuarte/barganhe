package com.barganhe.routine;

/** O que cada profissão faz em cada turno do horário de trabalho. */
public final class RoutinePlan {
    public enum Job { NADA, LAVOURA, PESCA, TOSQUIA, BANCA, OFICIO }

    /** Início do trabalho no relógio dos villagers. */
    private static final long WORK_START = 2000;
    /** Duração de um turno, em ticks (70 s). */
    private static final long SHIFT = 1400;

    /** seed separa os villagers, para não irem todos à barraca ao mesmo tempo. */
    public static Job of(String profession, long timeOfDay, int seed) {
        long turn = Math.floorDiv(timeOfDay - WORK_START, SHIFT) + Math.floorMod(seed, 12);
        return switch (profession) {
            case "none", "nitwit" -> Job.NADA;
            case "farmer" -> Math.floorMod(turn, 4) == 3 ? Job.BANCA : Job.LAVOURA;
            case "fisherman" -> Math.floorMod(turn, 4) == 3 ? Job.BANCA : Job.PESCA;
            case "shepherd" -> switch ((int) Math.floorMod(turn, 3)) {
                case 0 -> Job.TOSQUIA;
                case 1 -> Job.BANCA;
                default -> Job.OFICIO;
            };
            default -> Math.floorMod(turn, 2) == 0 ? Job.BANCA : Job.OFICIO;
        };
    }

    private RoutinePlan() {}
}
