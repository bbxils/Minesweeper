package minesweeper.gui;

import javax.swing.Timer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EffectTracker {
    private final Map<String, VisualEffect> effects = new LinkedHashMap<>();
    private final Runnable onChange;
    private final Timer timer;
    private boolean paused;
    private long lastTick;

    public EffectTracker(Runnable onChange) {
        this.onChange = onChange;
        this.timer = new Timer(50, e -> tick());
    }

    void add(VisualEffect effect) {
        // Такой же эффект на том же игроке заменяется новым
        effects.values().removeIf(old -> old.type == effect.type && old.onMe == effect.onMe);
        effects.put(effect.id, effect);
        if (!timer.isRunning()) {
            lastTick = System.currentTimeMillis();
            timer.start();
        }
        onChange.run();
    }

    void remove(String id) {
        if (effects.remove(id) != null) {
            onChange.run();
        }
    }

    void clear() {
        effects.clear();
        timer.stop();
        onChange.run();
    }

    void setPaused(boolean paused) {
        this.paused = paused;
    }

    boolean isStunned() {
        return effects.values().stream()
                .anyMatch(e -> e.onMe && e.type.name().equals("STUN"));
    }

    Collection<VisualEffect> all() {
        return effects.values();
    }

    List<VisualEffect> onMe() {
        List<VisualEffect> result = new ArrayList<>();
        for (VisualEffect e : effects.values()) {
            if (e.onMe) {
                result.add(e);
            }
        }
        return result;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        long passed = now - lastTick;
        lastTick = now;
        if (!paused) {
            effects.values().forEach(e -> e.remainingMs -= passed);
            // Подстраховка, если EFFECT_EXPIRED не пришёл
            effects.values().removeIf(e -> e.remainingMs < -1000);
        }
        if (effects.isEmpty()) {
            timer.stop();
        }
        onChange.run();
    }
}