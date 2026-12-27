package programs;

import com.battle.heroes.army.Army;
import com.battle.heroes.army.Unit;
import com.battle.heroes.army.programs.GeneratePreset;

import java.util.*;

public class GeneratePresetImpl implements GeneratePreset {
    private static final int LIMIT = 11;
    private static final int HEIGHT = 21;

    // Cross products keep equal fractions equal, without floating-point rounding.
    private static int compare(Unit a, Unit b) {
        int attack = Long.compare((long) b.getBaseAttack() * a.getCost(),
                                  (long) a.getBaseAttack() * b.getCost());
        if (attack != 0) return attack;
        return Long.compare((long) b.getHealth() * a.getCost(),
                            (long) a.getHealth() * b.getCost());
    }

    @Override
    public Army generate(List<Unit> unitList, int maxPoints) {
        List<Unit> types = new ArrayList<>();
        for (Unit u : unitList) {
            if (u != null && u.getCost() > 0 && u.getCost() <= maxPoints) types.add(u);
        }
        types.sort(GeneratePresetImpl::compare);
        List<Unit> units = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        int spent = 0;
        for (Unit type : types) {
            int count = counts.getOrDefault(type.getUnitType(), 0);
            while (count < LIMIT && units.size() < 3 * HEIGHT && type.getCost() <= maxPoints - spent) {
                int slot = units.size();
                // Fill the central lanes first, then the next column behind them.
                int offset = slot % HEIGHT;
                int y = HEIGHT / 2 + (offset % 2 == 0 ? offset / 2 : -(offset + 1) / 2);
                units.add(new Unit(type.getUnitType() + " " + (++count), type.getUnitType(),
                        type.getHealth(), type.getBaseAttack(), type.getCost(), type.getAttackType(),
                        copy(type.getAttackBonuses()), copy(type.getDefenceBonuses()),
                        2 - slot / HEIGHT, y));
                spent += type.getCost();
            }
            counts.put(type.getUnitType(), count);
        }
        Army army = new Army(units);
        army.setPoints(spent);
        return army;
    }

    private static Map<String, Double> copy(Map<String, Double> bonuses) {
        return bonuses == null ? new HashMap<>() : new HashMap<>(bonuses);
    }
}
