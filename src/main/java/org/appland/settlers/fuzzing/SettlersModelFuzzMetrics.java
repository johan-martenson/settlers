package org.appland.settlers.fuzzing;

import org.appland.settlers.model.GameMap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.LongAdder;

final class SettlersModelFuzzMetrics {

    private static final String OUTPUT_FILE = System.getenv("SETTLERS_FUZZ_METRICS");
    private static final int MAX_RECORDED_SITUATIONS = 10_000;
    private static final LongAdder inputs = new LongAdder();
    private static final LongAdder commands = new LongAdder();
    private static final LongAdder acceptedCommands = new LongAdder();
    private static final LongAdder rejectedCommands = new LongAdder();
    private static final LongAdder gameTicksAdvanced = new LongAdder();
    private static final Set<String> situations = ConcurrentHashMap.newKeySet();
    private static volatile int maximumOccupiedBuildings;

    static {
        if (OUTPUT_FILE != null && !OUTPUT_FILE.isBlank()) {
            var reporter = Executors.newSingleThreadScheduledExecutor(task -> {
                var thread = new Thread(task, "settlers-fuzz-metrics");
                thread.setDaemon(true);
                return thread;
            });
            reporter.scheduleAtFixedRate(SettlersModelFuzzMetrics::writeSnapshot, 30, 30, TimeUnit.SECONDS);
        }
    }

    private SettlersModelFuzzMetrics() { }

    static void inputStarted() {
        if (isEnabled()) {
            inputs.increment();
        }
    }

    static void commandStarted() {
        if (isEnabled()) {
            commands.increment();
        }
    }

    static void commandAccepted(long ticksAdvanced) {
        if (isEnabled()) {
            acceptedCommands.increment();
            gameTicksAdvanced.add(Math.max(0, ticksAdvanced));
        }
    }

    static void commandRejected() {
        if (isEnabled()) {
            rejectedCommands.increment();
        }
    }

    static void observeSituation(GameMap map) {
        if (!isEnabled()) {
            return;
        }

        int occupiedBuildings = 0;
        var buildingStates = map.getBuildings().stream()
                .map(building -> {
                    var position = building.getPosition();
                    return building.getClass().getName() + ":" + position.x + "," + position.y + ":"
                            + building.isReady() + ":" + building.isOccupied() + ":" + building.isDestroyed();
                })
                .sorted(Comparator.naturalOrder())
                .toList();

        for (var building : map.getBuildings()) {
            if (building.isOccupied()) {
                occupiedBuildings++;
            }
        }
        maximumOccupiedBuildings = Math.max(maximumOccupiedBuildings, occupiedBuildings);

        if (situations.size() < MAX_RECORDED_SITUATIONS) {
            var signature = String.join("|", buildingStates)
                    + ";roads=" + map.getRoads().size()
                    + ";flags=" + map.getFlags().size()
                    + ";time=" + map.getTime();
            situations.add(signature);
        }
    }

    private static boolean isEnabled() {
        return OUTPUT_FILE != null && !OUTPUT_FILE.isBlank();
    }

    private static void writeSnapshot() {
        try {
            var path = Path.of(OUTPUT_FILE);
            if (path.getParent() != null) {
                Files.createDirectories(path.getParent());
            }
            var snapshot = "%s inputs=%d commands=%d accepted=%d rejected=%d ticks_advanced=%d max_occupied_buildings=%d unique_situations=%d%n"
                    .formatted(Instant.now(), inputs.sum(), commands.sum(), acceptedCommands.sum(),
                            rejectedCommands.sum(), gameTicksAdvanced.sum(), maximumOccupiedBuildings, situations.size());
            Files.writeString(path, snapshot, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Unable to write Settlers fuzz metrics: " + e.getMessage());
        }
    }
}
