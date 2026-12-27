package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.PrintBattleLog;
import com.battle.heroes.army.programs.SimulateBattle;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SimulateBattleImpl implements SimulateBattle {
    // The game injects this field when loading the module.
    private PrintBattleLog printBattleLog;

    public void setPrintBattleLog(PrintBattleLog logger) {
        this.printBattleLog = logger;
    }

    private static List<Unit> active(Army army) {
        List<Unit> units = new ArrayList<>();
        for (Unit u : army.getUnits()) {
            if (u.isAlive() && u.getProgram() != null) units.add(u);
        }
        return units;
    }

    @Override
    public void simulate(Army playerArmy, Army computerArmy) throws InterruptedException {
        List<Unit> players = active(playerArmy);
        List<Unit> computers = active(computerArmy);
        Comparator<Unit> strongest = Comparator.comparingInt(Unit::getBaseAttack).reversed();
        while (!players.isEmpty() && !computers.isEmpty()) {
            players.sort(strongest);
            computers.sort(strongest);
            int i = 0, j = 0;
            int playerCount = players.size(), computerCount = computers.size();
            boolean playerTurn = players.get(0).getBaseAttack() >= computers.get(0).getBaseAttack();
            boolean foundTarget = false;
            while (playerCount > 0 && computerCount > 0) {
                // Skipping a casualty does not consume the side's turn.
                while (i < players.size() && !players.get(i).isAlive()) i++;
                while (j < computers.size() && !computers.get(j).isAlive()) j++;
                if (i == players.size() && j == computers.size()) break;
                boolean playerActs = j == computers.size() || (playerTurn && i < players.size());
                Unit actor = playerActs ? players.get(i++) : computers.get(j++);
                Unit target = actor.getProgram().attack();
                if (printBattleLog != null) printBattleLog.printBattleLog(actor, target);
                if (target != null) {
                    foundTarget = true;
                    if (!target.isAlive() && target.getProgram() != null) {
                        if (playerActs) computerCount--;
                        else playerCount--;
                    }
                }
                if (!actor.isAlive()) {
                    if (playerActs) playerCount--;
                    else computerCount--;
                }
                playerTurn = !playerActs;
            }
            if (!foundTarget) return;
            players.removeIf(u -> !u.isAlive());
            computers.removeIf(u -> !u.isAlive());
        }
    }
}

