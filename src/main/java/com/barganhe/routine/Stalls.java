package com.barganhe.routine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Acha barracas de venda pelos blocos: um teto de lã (ou tapete) apoiado em cercas, com lugar para ficar
 * embaixo. Vale para as barracas geradas nas vilas e para as construídas pelo jogador.
 */
public final class Stalls {
    public enum Cell { LIVRE, CHAO, CERCA, TETO }

    public interface Grid {
        Cell at(int x, int y, int z);
    }

    public record Spot(int x, int y, int z) {}

    /** Menos que isso é poste de luz (um bloco de lã); mais que isso é telhado de casa. */
    private static final int MIN_ROOF = 4, MAX_ROOF = 40;

    public static List<Spot> find(Grid grid, int minX, int maxX, int minY, int maxY, int minZ, int maxZ) {
        List<Spot> spots = new ArrayList<>();
        Set<Spot> seen = new HashSet<>();
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x <= maxX; x++) {
                for (int z = minZ; z <= maxZ; z++) {
                    if (grid.at(x, y, z) != Cell.TETO || !seen.add(new Spot(x, y, z))) continue;
                    List<Spot> roof = roof(grid, new Spot(x, y, z), seen, minX, maxX, minZ, maxZ);
                    if (roof.size() < MIN_ROOF || roof.size() > MAX_ROOF) continue;
                    if (roof.stream().filter(r -> grid.at(r.x(), r.y() - 1, r.z()) == Cell.CERCA).count() < 2) continue;
                    Spot stand = stand(grid, roof);
                    // Teto em degraus vira duas camadas da mesma barraca.
                    if (stand != null && spots.stream().noneMatch(s -> Math.abs(s.x() - stand.x()) <= 2
                            && Math.abs(s.z() - stand.z()) <= 2 && Math.abs(s.y() - stand.y()) <= 2)) {
                        spots.add(stand);
                    }
                }
            }
        }
        return spots;
    }

    private static List<Spot> roof(Grid grid, Spot start, Set<Spot> seen, int minX, int maxX, int minZ, int maxZ) {
        List<Spot> roof = new ArrayList<>();
        ArrayDeque<Spot> open = new ArrayDeque<>(List.of(start));
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!open.isEmpty()) {
            Spot spot = open.poll();
            roof.add(spot);
            for (int[] side : sides) {
                Spot next = new Spot(spot.x() + side[0], spot.y(), spot.z() + side[1]);
                if (next.x() < minX || next.x() > maxX || next.z() < minZ || next.z() > maxZ) continue;
                if (grid.at(next.x(), next.y(), next.z()) == Cell.TETO && seen.add(next)) open.add(next);
            }
        }
        return roof;
    }

    /** O lugar sob o teto, mais perto do meio, com chão firme e altura para um villager. */
    private static Spot stand(Grid grid, List<Spot> roof) {
        double cx = roof.stream().mapToInt(Spot::x).average().orElse(0);
        double cz = roof.stream().mapToInt(Spot::z).average().orElse(0);
        Spot best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Spot r : roof) {
            for (int y = r.y() - 2; y >= r.y() - 4; y--) {
                if (grid.at(r.x(), y, r.z()) != Cell.LIVRE || grid.at(r.x(), y + 1, r.z()) != Cell.LIVRE
                        || grid.at(r.x(), y - 1, r.z()) != Cell.CHAO) continue;
                double distance = (r.x() - cx) * (r.x() - cx) + (r.z() - cz) * (r.z() - cz);
                if (distance < bestDistance) {
                    best = new Spot(r.x(), y, r.z());
                    bestDistance = distance;
                }
                break;
            }
        }
        return best;
    }

    private Stalls() {}
}
