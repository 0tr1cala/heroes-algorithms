package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.Edge;
import com.battle.heroes.army.programs.Program;
import com.battle.heroes.army.programs.computer.ComputerArcherProgram;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.*;
import java.util.function.Supplier;

public class AlgorithmTests {
    private static int checks;

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
        checks++;
    }

    private static Unit unit(String name, int health, int attack, int price, int x, int y) {
        return new Unit(name, name, health, attack, price, "Melee",
                new HashMap<>(), new HashMap<>(), x, y);
    }

    private static Unit at(int x, int y) {
        return unit("U", 10, 1, 5, x, y);
    }

    private static void preset() {
        var generator = new GeneratePresetImpl();
        Unit a = unit("A", 30, 8, 4, 0, 0);
        Unit b = unit("B", 20, 4, 2, 0, 0);
        Unit c = unit("C", 100, 1, 1, 0, 0);
        var types = List.of(a, c, b, b);
        check(generator.generate(types, 0).getUnits().isEmpty(), "zero budget");
        check(generator.generate(List.of(a), 3).getUnits().isEmpty(), "unaffordable");
        Army army = generator.generate(types, 27);
        check(army.getPoints() == 27 && army.getUnits().size() == 13, "budget and remainder");
        check(army.getUnits().get(0).getUnitType().equals("B"), "health tie break");
        check(army.getUnits().get(11).getUnitType().equals("A"), "attack priority");
        army.getUnits().get(0).getAttackBonuses().put("A", 1.0);
        check(b.getAttackBonuses().isEmpty(), "independent copies");
        Army full = generator.generate(List.of(a,b,c,unit("D", 10, 3, 5, 0, 0)), 1500);
        Set<Integer> cells = new HashSet<>();
        Set<String> names = new HashSet<>();
        for (Unit u : full.getUnits()) {
            int x = u.getxCoordinate(), y = u.getyCoordinate();
            check(x >= 0 && x < 3 && y >= 0 && y < 21, "deployment");
            cells.add(21 * x + y);
            names.add(u.getName());
        }
        check(cells.size() == 44 && names.size() == 44, "unique cells and names");
        check(full.getPoints() == full.getUnits().stream().mapToInt(Unit::getCost).sum(), "points");
    }

    private static void targets() {
        var finder = new SuitableForAttackUnitsFinderImpl();
        Unit a = at(0, 5), b = at(2, 5), c = at(1, 4);
        var rows = List.of(List.of(b), List.of(c), List.of(a));
        check(finder.getSuitableUnits(rows, true).equals(List.of(c,b)), "left army");
        b.setAlive(false);
        check(finder.getSuitableUnits(rows, true).equals(List.of(c,a)), "dead cover");
        Unit d = at(24, 1), e = at(26, 1);
        check(finder.getSuitableUnits(List.of(List.of(e,d)), false).equals(List.of(d)), "right army");
        check(finder.getSuitableUnits(List.of(List.of(), List.of(b)), true).isEmpty(), "no target");
    }

    private static void paths() {
        var finder = new UnitTargetPathFinderImpl();
        Unit a = at(1,2), b = at(0,0);
        List<Edge> path = finder.getTargetPath(a,b,List.of(a,b));
        check(path.size() == 3 && path.get(1).getX() == 0 && path.get(1).getY() == 1, "example");
        check(finder.getTargetPath(a,a,List.of(a)).size() == 1, "same cell");
        List<Unit> wall = new ArrayList<>();
        for (int y = 0; y < 21; y++) wall.add(at(1,y));
        Unit goal = at(2,0);
        check(finder.getTargetPath(b,goal,wall).isEmpty(), "sealed wall");
        wall.get(4).setAlive(false);
        path = finder.getTargetPath(b,goal,wall);
        check(path.size() == 9, "shortest detour");
        for (int i = 1; i < path.size(); i++) {
            Edge p = path.get(i-1), q = path.get(i);
            check(Math.max(Math.abs(p.getX()-q.getX()), Math.abs(p.getY()-q.getY())) == 1, "step");
            check(q.getX() != 1 || q.getY() == 4, "wall");
        }
        for (int x = 0; x < 27; x++) {
            for (int y = 0; y < 21; y++) {
                path = finder.getTargetPath(b,at(x,y),List.of());
                Edge end = path.get(path.size()-1);
                check(path.size() == Math.max(x,y)+1 && end.getX()==x && end.getY()==y, "empty board");
            }
        }
    }

    private static void action(Unit u, Supplier<Unit> attack) {
        u.setProgram(new Program(u, null, null, null) {
            public Unit attack() { return attack.get(); }
        });
    }

    private static void battles() throws InterruptedException {
        var battle = new SimulateBattleImpl();
        List<String> log = new ArrayList<>();
        battle.setPrintBattleLog((u,t) -> log.add(u.getName() + (t == null ? "-" : t.getName())));
        Unit a = unit("A", 5, 8, 1, 24, 1), b = unit("B", 5, 4, 1, 25, 2);
        Unit c = unit("C", 5, 7, 1, 1, 2), d = unit("D", 5, 3, 1, 2, 1);
        action(a, () -> { c.setAlive(false); return c; });
        action(c, () -> { throw new AssertionError("dead turn"); });
        action(d, () -> null);
        action(b, () -> { d.setAlive(false); return d; });
        battle.simulate(new Army(List.of(b,a)), new Army(List.of(d,c)));
        check(log.equals(List.of("AC","D-","BD")), "order and skipped death");
        log.clear();
        action(a, () -> null);
        action(b, () -> null);
        battle.simulate(new Army(List.of(a)), new Army(List.of(b)));
        check(log.equals(List.of("A-","B-")), "stalemate");
        log.clear();
        action(a, () -> { a.setAlive(false); b.setAlive(false); return b; });
        battle.simulate(new Army(List.of(a)), new Army(List.of(b)));
        check(log.equals(List.of("AB")), "simultaneous deaths");
        log.clear();
        Unit archer = unit("R", 10, 4, 1, 0, 0), victim = at(24,0);
        Army first = new Army(List.of(victim)), second = new Army(List.of(archer));
        archer.setProgram(new ComputerArcherProgram(archer,second,first,new GameSpeedUtil(0)));
        action(victim, () -> null);
        battle.simulate(first,second);
        check(!victim.isAlive() && log.equals(List.of("RU","U-","RU","U-","RU")), "real archer");
        log.clear();
        battle.simulate(first, second);
        check(log.isEmpty(), "already over");
        List<Unit> many = new ArrayList<>();
        for (int i = 0; i < 10000; i++) {
            Unit u = unit("X", 10, i % 23, 1, 0, 0);
            action(u, () -> null);
            many.add(u);
        }
        action(archer, () -> null);
        battle.simulate(new Army(many), second);
        check(log.size() == 10001, "uneven armies and load");
    }

    public static void main(String[] args) throws InterruptedException {
        preset();
        targets();
        paths();
        battles();
        System.out.println("OK: " + checks + " checks");
    }
}
