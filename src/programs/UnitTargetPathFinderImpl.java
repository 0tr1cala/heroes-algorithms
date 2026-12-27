package programs;

import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.UnitTargetPathFinder;

import java.util.*;

public class UnitTargetPathFinderImpl implements UnitTargetPathFinder {
    private static final int WIDTH = 27, HEIGHT = 21, SIZE = WIDTH * HEIGHT;
    private static final int FREE = -1, BLOCKED = -2;

    private static int index(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT ? y * WIDTH + x : -1;
    }

    @Override
    public List<Edge> getTargetPath(Unit attackUnit, Unit targetUnit, List<Unit> existingUnitList) {
        int start = index(attackUnit.getxCoordinate(), attackUnit.getyCoordinate());
        int goal = index(targetUnit.getxCoordinate(), targetUnit.getyCoordinate());
        if (start < 0 || goal < 0) return new ArrayList<>();

        int[] parent = new int[SIZE];
        Arrays.fill(parent, FREE);
        for (Unit unit : existingUnitList) {
            if (unit == null || !unit.isAlive()) continue;
            int cell = index(unit.getxCoordinate(), unit.getyCoordinate());
            if (cell >= 0) parent[cell] = BLOCKED;
        }
        parent[goal] = FREE;
        parent[start] = start;
        int[] queue = new int[SIZE];
        int head = 0, tail = 0;
        queue[tail++] = start;
        while (head < tail && parent[goal] == FREE) {
            int cell = queue[head++];
            int x = cell % WIDTH, y = cell / WIDTH;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    int next = index(x + dx, y + dy);
                    if (next < 0 || parent[next] != FREE) continue;
                    parent[next] = cell;
                    queue[tail++] = next;
                }
            }
        }
        List<Edge> path = new ArrayList<>();
        if (parent[goal] == FREE) return path;
        for (int cell = goal; ; cell = parent[cell]) {
            path.add(new Edge(cell % WIDTH, cell / WIDTH));
            if (cell == start) break;
        }
        Collections.reverse(path);
        return path;
    }
}
