package org.appland.settlers.fuzzing;

/** Jazzer entry point for the model driver's existing byte input format. */
public final class SettlersModelJazzerTarget {
    private SettlersModelJazzerTarget() {}

    /** Executes one model fuzzing input. */
    public static void fuzzerTestOneInput(byte[] input) throws Exception {
        SettlersModelDriver.run(input);
    }
}
