package com.nobetci;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.extension.*;

/** Test bitince konsola "GEÇTİ KK-2 ..." gibi okunur bir satır yazar. */
public class KkRapor implements TestWatcher {
    private static final PrintStream YAZ = new PrintStream(System.out, true, StandardCharsets.UTF_8);

    @Override public void testSuccessful(ExtensionContext c) { YAZ.println("  GEÇTİ  " + c.getDisplayName()); }
    @Override public void testFailed(ExtensionContext c, Throwable t) { YAZ.println("  KALDI  " + c.getDisplayName() + "\n         " + t.getMessage()); }
}
