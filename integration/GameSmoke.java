import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.computer.ComputerKnightProgram;
import com.battle.heroes.army.programs.user.UserKnightProgram;
import com.battle.heroes.loader.ClassLoader;
import com.battle.heroes.util.GameSpeedUtil;

import java.util.*;

public class GameSmoke {
    public static void main(String[] args) throws Exception {
        var generator = ClassLoader.getGeneratePreset();
        var battle = ClassLoader.getSimulateBattle();
        var targets = ClassLoader.getSuitableForAttackUnitsFinder();
        var paths = ClassLoader.getUnitTargetPathFinder();
        for (Object algorithm : List.of(generator, battle, targets, paths)) {
            System.out.println(algorithm.getClass().getName());
        }
        Unit knight = new Unit("Player", "Knight", 20, 7, 50, "Melee",
                new HashMap<>(), new HashMap<>(), 24, 10);
        Army player = new Army(new ArrayList<>(List.of(knight)));
        Army computer = generator.generate(List.of(knight), 100);
        if (computer.getUnits().size() != 2) throw new AssertionError("preset");
        var speed = new GameSpeedUtil(0);
        knight.setProgram(new UserKnightProgram(knight, player, computer, speed, targets, paths));
        for (Unit u : computer.getUnits()) {
            u.setProgram(new ComputerKnightProgram(u, computer, player, speed, targets, paths));
        }
        List<String> log = new ArrayList<>();
        PrintBattleLog logger = (u, t) -> log.add(u.getName() + " -> " + (t == null ? "-" : t.getName()));
        battle.getClass().getMethod("setPrintBattleLog", PrintBattleLog.class).invoke(battle, logger);
        battle.simulate(player, computer);
        log.forEach(System.out::println);
        if (log.isEmpty() || knight.isAlive() || computer.getUnits().stream().noneMatch(Unit::isAlive)) {
            throw new AssertionError("battle outcome");
        }
        System.out.println("OK: computer wins");
    }
}
