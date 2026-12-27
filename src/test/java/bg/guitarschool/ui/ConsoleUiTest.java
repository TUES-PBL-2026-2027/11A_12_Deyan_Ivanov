package bg.guitarschool.ui;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleUiTest {

    private String run(String input) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        new ConsoleUi(null, null, null, null, null, new Scanner(input), out).run();
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @Test
    void unknownOptionDoesNotStopTheMenu() {
        String output = run("abc\n0\n");

        assertTrue(output.contains("Няма такава опция."));
        assertTrue(output.contains("Довиждане!"));
    }

    @Test
    void endOfInputClosesTheMenu() {
        assertTrue(run("").contains("Входът приключи."));
    }
}
